package com.insider.referral.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insider.referral.file.StorageService;

/** Confirm the email from a link; forgot / reset / change password; links work once and expire. */
@SpringBootTest(properties = {"app.accounts.auto-approve=true", "app.admin.email=admin@mail.test", "app.admin.password=admin-pass-123",
        "app.jobs.expiry-delay=PT1H", "app.jobs.interview-confirm-delay=PT1H"})
@AutoConfigureMockMvc
@Import({TestDatabase.class, TestMailbox.class})
class AccountEmailIntegrationTest {
    private static final String CONFIRM = "Confirm your email", RESET = "Reset your password", CHANGED = "Your password was changed";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired javax.sql.DataSource dataSource;
    @MockBean StorageService storage;

    @Test
    void confirmEmail() throws Exception {
        JsonNode reg = register("confirm@mail.test", "confirm-me");
        String token = reg.get("accessToken").asText();
        get(token, "/api/v1/me").andExpect(jsonPath("$.emailVerified").value(false)).andExpect(jsonPath("$.hasPassword").value(true));
        String link = TestMailbox.token("confirm@mail.test", CONFIRM);
        assertThat(TestMailbox.last("confirm@mail.test", CONFIRM).orElseThrow().text()).contains("/verify-email?token=");

        post(null, "/api/v1/auth/email/verify", Map.of("token", "nope")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
        // asking again replaces the first link
        post(token, "/api/v1/me/email/verification", Map.of()).andExpect(status().isNoContent());
        String second = TestMailbox.token("confirm@mail.test", CONFIRM);
        assertThat(second).isNotEqualTo(link);
        post(null, "/api/v1/auth/email/verify", Map.of("token", link)).andExpect(status().isBadRequest());

        // the link works without being signed in, once
        post(null, "/api/v1/auth/email/verify", Map.of("token", second)).andExpect(status().isNoContent());
        get(token, "/api/v1/me").andExpect(jsonPath("$.emailVerified").value(true));
        post(null, "/api/v1/auth/email/verify", Map.of("token", second)).andExpect(status().isBadRequest());
        post(token, "/api/v1/me/email/verification", Map.of()).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_VERIFIED"));

        // the admin sees it in the user list
        String admin = body(post(null, "/api/v1/auth/login", Map.of("email", "admin@mail.test", "password", "admin-pass-123"))).get("accessToken").asText();
        assertThat(body(get(admin, "/api/v1/admin/users?q=confirm@mail.test")).get("content").get(0).get("emailVerified").asBoolean()).isTrue();
    }

    @Test
    void forgotAndResetPassword() throws Exception {
        JsonNode reg = register("forgot@mail.test", "forgot-me");
        String oldRefresh = reg.get("refreshToken").asText();

        // the same answer for an unknown email, and nothing is sent
        int before = TestMailbox.SENT.size();
        post(null, "/api/v1/auth/password/forgot", Map.of("email", "nobody@mail.test")).andExpect(status().isNoContent());
        assertThat(TestMailbox.SENT).hasSize(before);

        post(null, "/api/v1/auth/password/forgot", Map.of("email", " FORGOT@mail.test ")).andExpect(status().isNoContent());
        String first = TestMailbox.token("forgot@mail.test", RESET);
        post(null, "/api/v1/auth/password/forgot", Map.of("email", "forgot@mail.test")).andExpect(status().isNoContent());
        String link = TestMailbox.token("forgot@mail.test", RESET);
        assertThat(TestMailbox.last("forgot@mail.test", RESET).orElseThrow().text()).contains("/reset-password?token=");

        post(null, "/api/v1/auth/password/reset", Map.of("token", first, "newPassword", "brand-new-pass"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_TOKEN"));    // replaced by the newer link
        post(null, "/api/v1/auth/password/reset", Map.of("token", link, "newPassword", "short")).andExpect(status().isBadRequest());
        post(null, "/api/v1/auth/password/reset", Map.of("token", link, "newPassword", "brand-new-pass")).andExpect(status().isNoContent());
        post(null, "/api/v1/auth/password/reset", Map.of("token", link, "newPassword", "another-pass-1")).andExpect(status().isBadRequest());

        // old password out, new one in; every old session ended; the owner is told; the email counts as confirmed
        login("forgot@mail.test", "password123").andExpect(status().isUnauthorized());
        String token = body(login("forgot@mail.test", "brand-new-pass").andExpect(status().isOk())).get("accessToken").asText();
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/refresh").header("X-Client", "mobile")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("refreshToken", oldRefresh))))
                .andExpect(status().isUnauthorized());
        assertThat(TestMailbox.last("forgot@mail.test", CHANGED)).isPresent();
        get(token, "/api/v1/me").andExpect(jsonPath("$.emailVerified").value(true));

        // a link older than an hour doesn't work
        post(null, "/api/v1/auth/password/forgot", Map.of("email", "forgot@mail.test")).andExpect(status().isNoContent());
        String late = TestMailbox.token("forgot@mail.test", RESET);
        try (var c = dataSource.getConnection(); var st = c.prepareStatement(
                "update account_tokens set expires_at = now() - interval '1 minute' where used_at is null and purpose = 'RESET_PASSWORD'")) {
            st.executeUpdate();
        }
        post(null, "/api/v1/auth/password/reset", Map.of("token", late, "newPassword", "late-pass-123")).andExpect(status().isBadRequest());

        // and asking too often is limited (3 an hour per email)
        post(null, "/api/v1/auth/password/forgot", Map.of("email", "forgot@mail.test")).andExpect(status().isTooManyRequests());
    }

    @Test
    void changePassword() throws Exception {
        String token = register("change@mail.test", "change-me").get("accessToken").asText();
        post(token, "/api/v1/me/password", Map.of("currentPassword", "wrong-one", "newPassword", "changed-pass-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
        post(token, "/api/v1/me/password", Map.of("currentPassword", "password123", "newPassword", "changed-pass-1"))
                .andExpect(status().isNoContent());
        login("change@mail.test", "changed-pass-1").andExpect(status().isOk());
        assertThat(TestMailbox.last("change@mail.test", CHANGED)).isPresent();
        post(null, "/api/v1/me/password", Map.of("newPassword", "x-pass-1234")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ helpers

    private JsonNode register(String email, String linkedin) throws Exception {
        return body(mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/register").header("X-Client", "mobile")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(Map.of("email", email, "password", "password123",
                        "role", "CANDIDATE", "fullName", "Mail Tester", "linkedinUrl", "linkedin.com/in/" + linkedin))))
                .andExpect(status().isCreated()));
    }

    private ResultActions login(String email, String password) throws Exception {
        return post(null, "/api/v1/auth/login", Map.of("email", email, "password", password));
    }

    private JsonNode body(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private ResultActions post(String token, String url, Object body) throws Exception {
        return mvc.perform(auth(MockMvcRequestBuilders.post(url), token).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    private ResultActions get(String token, String url) throws Exception {
        return mvc.perform(auth(MockMvcRequestBuilders.get(url), token));
    }

    private static MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder b, String token) {
        return token == null ? b : b.header("Authorization", "Bearer " + token);
    }
}
