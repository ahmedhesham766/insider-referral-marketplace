package com.insider.referral.user;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.google.api.client.json.webtoken.JsonWebSignature;
import com.google.auth.oauth2.TokenVerifier;
import com.insider.referral.common.ApiException;

/**
 * Checks a Google Sign-In ID token: Google's signature, expiry, issuer, and that it was issued for
 * our OAuth client id ({@code app.google.client-id}). Without a client id Google sign-in is off.
 */
public interface GoogleTokenVerifier {
    record GoogleIdentity(String subject, String email, String name) {}

    boolean enabled();

    String clientId();

    GoogleIdentity verify(String idToken);

    @Component
    class Default implements GoogleTokenVerifier {
        private static final java.util.Set<String> ISSUERS = java.util.Set.of("accounts.google.com", "https://accounts.google.com");
        private final String clientId;
        private final TokenVerifier verifier;

        public Default(@Value("${app.google.client-id:}") String clientId) {
            this.clientId = clientId == null ? "" : clientId.trim();
            this.verifier = this.clientId.isEmpty() ? null
                    : TokenVerifier.newBuilder().setAudience(this.clientId).build();
        }

        @Override public boolean enabled() { return verifier != null; }

        @Override public String clientId() { return enabled() ? clientId : null; }

        @Override
        public GoogleIdentity verify(String idToken) {
            if (!enabled()) throw ApiException.badRequest("GOOGLE_DISABLED", "Google sign-in is not configured");
            JsonWebSignature jws;
            try {
                jws = verifier.verify(idToken);
            } catch (TokenVerifier.VerificationException | RuntimeException e) {
                throw invalid();
            }
            if (!ISSUERS.contains(jws.getPayload().getIssuer())) throw invalid();
            Map<String, Object> p = jws.getPayload();
            Object verified = p.get("email_verified");
            String email = (String) p.get("email");
            if (email == null || !(Boolean.TRUE.equals(verified) || "true".equals(verified))) {
                throw ApiException.badRequest("GOOGLE_EMAIL_NOT_VERIFIED", "Your Google email is not verified");
            }
            return new GoogleIdentity(jws.getPayload().getSubject(), email, (String) p.get("name"));
        }

        private static ApiException invalid() {
            return new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_TOKEN_INVALID", "Google sign-in failed, try again");
        }
    }
}
