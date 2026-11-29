package com.insider.referral.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull Role role,
            @NotBlank @Size(max = 255) String fullName,
            String phone,
            @NotBlank String linkedinUrl,
            @Pattern(regexp = "ar|en") String locale) {}

    /** First call sends only idToken; a new user then sends it again with the sign-up fields. */
    public record GoogleAuthRequest(
            @NotBlank String idToken,
            Role role,
            @Size(max = 255) String fullName,
            String phone,
            String linkedinUrl,
            @Pattern(regexp = "ar|en") String locale) {}

    public record GoogleConfigResponse(String clientId) {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record VerifyPhoneRequest(@NotBlank @Pattern(regexp = "\\d{6}") String code) {}

    public record TokenResponse(String accessToken, String refreshToken, long expiresIn, MeResponse user) {}

    public record MeResponse(Long id, Role role, String email, String phone, boolean phoneVerified,
                             String linkedinUrl, String locale) {
        public static MeResponse of(User u) {
            return new MeResponse(u.getId(), u.getRole(), u.getEmail(), u.getPhone(), u.isPhoneVerified(),
                    u.getLinkedinUrl(), u.getLocale());
        }
    }
}
