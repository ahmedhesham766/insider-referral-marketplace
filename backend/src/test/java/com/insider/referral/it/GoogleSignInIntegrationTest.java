package com.insider.referral.it;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.insider.referral.common.ApiException;
import com.insider.referral.file.StorageService;
import com.insider.referral.user.GoogleTokenVerifier;
import com.insider.referral.user.GoogleTokenVerifier.GoogleIdentity;
import com.insider.referral.user.SmsSender;

/** Sign in with Google: sign-up completion, linking by email, no password login for Google-only accounts. */
@SpringBootTest(properties = {"app.jobs.expiry-delay=PT1H", "app.jobs.interview-confirm-delay=PT1H"})
@AutoConfigureMockMvc
@Import(TestDatabase.class)
class GoogleSignInIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @MockBean StorageService storage;
    @MockBean SmsSender sms;
    @MockBean GoogleTokenVerifier google;

    private ResultActions google(Map<String, Object> body) throws Exception {
        return mvc.perform(post("/api/v1/auth/google").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }

    @Test
    void newUserFinishesSignUpThenSignsInWithGoogleOnly() throws Exception {
        when(google.verify("tok-new")).thenReturn(new GoogleIdentity("sub-new", "New.User@Gmail.com", "New User"));

        google(Map.of("idToken", "tok-new"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("GOOGLE_SIGNUP_REQUIRED"));

        Map<String, Object> signup = new HashMap<>(Map.of("idToken", "tok-new", "role", "CANDIDATE", "fullName", "New User",
                "linkedinUrl", "linkedin.com/in/google-new"));
        String access = json.readTree(google(signup).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).get("accessToken").asText();
        // no phone number and no SMS check needed to use the app
        mvc.perform(get("/api/v1/candidate/profile").header("Authorization", "Bearer " + access)).andExpect(status().isOk());

        google(Map.of("idToken", "tok-new")).andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("new.user@gmail.com"))
                .andExpect(jsonPath("$.user.phoneVerified").value(false))
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("ir_refresh=")));

        // next time the token alone is enough
        google(Map.of("idToken", "tok-new")).andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("CANDIDATE"));

        // a Google-only account has no password to log in with
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", "new.user@gmail.com", "password", "anything123"))))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
    }

    @Test
    void existingPasswordAccountIsLinkedByVerifiedEmail() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of("email", "linked@example.com", "password", "password123", "role", "REFERRER",
                        "fullName", "Linked", "phone", "01077770002", "linkedinUrl", "linkedin.com/in/google-linked"))))
                .andExpect(status().isCreated());
        when(google.verify("tok-link")).thenReturn(new GoogleIdentity("sub-link", "linked@example.com", "Linked"));

        google(Map.of("idToken", "tok-link")).andExpect(status().isOk()).andExpect(jsonPath("$.user.role").value("REFERRER"));
        // password login still works
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("email", "linked@example.com", "password", "password123"))))
                .andExpect(status().isOk());
    }

    @Test
    void badTokenAndConfigEndpoint() throws Exception {
        when(google.verify(anyString())).thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_TOKEN_INVALID", "x"));
        google(Map.of("idToken", "forged")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("GOOGLE_TOKEN_INVALID"));

        when(google.clientId()).thenReturn("123.apps.googleusercontent.com");
        mvc.perform(get("/api/v1/auth/google/config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.clientId").value("123.apps.googleusercontent.com"));
    }

    @Test
    void signUpCannotCreateAdmins() throws Exception {
        when(google.verify(eq("tok-admin"))).thenReturn(new GoogleIdentity("sub-admin", "boss@example.com", "Boss"));
        google(Map.of("idToken", "tok-admin", "role", "ADMIN", "fullName", "Boss", "phone", "01077770003",
                "linkedinUrl", "linkedin.com/in/google-boss")).andExpect(status().isForbidden());
    }
}
