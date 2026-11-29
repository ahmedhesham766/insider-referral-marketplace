package com.insider.referral.user;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insider.referral.common.ApiException;
import com.insider.referral.common.RateLimiter;
import com.insider.referral.profile.CandidateProfile;
import com.insider.referral.profile.CandidateProfileRepository;
import com.insider.referral.profile.ReferrerProfile;
import com.insider.referral.profile.ReferrerProfileRepository;
import com.insider.referral.security.Hashing;
import com.insider.referral.security.JwtService;
import com.insider.referral.settings.SettingKey;
import com.insider.referral.settings.SettingsService;
import com.insider.referral.user.AuthDtos.*;

@Service
public class AuthService {
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final UserRepository users;
    private final BlacklistRepository blacklist;
    private final RefreshTokenRepository refreshTokens;
    private final PhoneOtpRepository otps;
    private final CandidateProfileRepository candidates;
    private final ReferrerProfileRepository referrers;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final SmsSender sms;
    private final SettingsService settings;
    private final RateLimiter rateLimiter;
    private final GoogleTokenVerifier google;
    private final Clock clock;
    private final Duration refreshTtl;

    public AuthService(UserRepository users, BlacklistRepository blacklist, RefreshTokenRepository refreshTokens,
                       PhoneOtpRepository otps, CandidateProfileRepository candidates,
                       ReferrerProfileRepository referrers, PasswordEncoder encoder, JwtService jwt, SmsSender sms,
                       SettingsService settings, RateLimiter rateLimiter, GoogleTokenVerifier google, Clock clock,
                       @Value("${app.jwt.refresh-ttl:P30D}") Duration refreshTtl) {
        this.users = users;
        this.blacklist = blacklist;
        this.refreshTokens = refreshTokens;
        this.otps = otps;
        this.candidates = candidates;
        this.referrers = referrers;
        this.encoder = encoder;
        this.jwt = jwt;
        this.sms = sms;
        this.settings = settings;
        this.rateLimiter = rateLimiter;
        this.google = google;
        this.clock = clock;
        this.refreshTtl = refreshTtl;
    }

    @Transactional
    public TokenResponse register(RegisterRequest r) {
        User u = createUser(r.role(), r.email(), encoder.encode(r.password()), null, r.fullName(), r.phone(),
                r.linkedinUrl(), r.locale());
        return issueTokens(u);
    }

    /**
     * Sign in with Google. A known Google account (or an existing account with the same, Google-verified
     * email, which gets linked) is signed in. A new one gets GOOGLE_SIGNUP_REQUIRED until the client sends
     * the token again with role, name and LinkedIn (phone optional); referrer verification still applies.
     */
    @Transactional
    public TokenResponse google(GoogleAuthRequest r, String clientIp) {
        rateLimiter.check("google-ip:" + clientIp, 50, Duration.ofMinutes(15));
        GoogleTokenVerifier.GoogleIdentity g = google.verify(r.idToken());
        var existing = users.findByGoogleSub(g.subject()).or(() -> users.findByEmailIgnoreCase(Normalizers.email(g.email())));
        if (existing.isPresent()) {
            User u = existing.get();
            requireActive(u);
            if (u.getGoogleSub() == null) u.setGoogleSub(g.subject());
            return issueTokens(u);
        }
        if (r.role() == null || isBlank(r.fullName()) || isBlank(r.linkedinUrl())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "GOOGLE_SIGNUP_REQUIRED", "Finish creating your account");
        }
        return issueTokens(createUser(r.role(), g.email(), null, g.subject(), r.fullName(), r.phone(), r.linkedinUrl(), r.locale()));
    }

    public GoogleConfigResponse googleConfig() {
        return new GoogleConfigResponse(google.clientId());
    }

    private User createUser(Role role, String rawEmail, String passwordHash, String googleSub, String fullName,
                            String rawPhone, String rawLinkedin, String locale) {
        if (role == Role.ADMIN) throw ApiException.forbidden("Admins cannot self-register");
        String email = Normalizers.email(rawEmail);
        String phone = Normalizers.phone(rawPhone);
        String linkedin = Normalizers.linkedin(rawLinkedin);

        // Blocks stick: a blocked user's phone + LinkedIn can't come back (spec 3.1, 7).
        if ((phone != null && blacklist.existsByPhone(phone)) || blacklist.existsByLinkedinUrl(linkedin)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "BLACKLISTED", "This phone or LinkedIn profile is not allowed on the platform");
        }
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("EMAIL_TAKEN", "Email already registered");
        if (phone != null && users.existsByPhone(phone)) throw ApiException.conflict("PHONE_TAKEN", "Phone already registered");
        if (users.existsByLinkedinUrl(linkedin)) throw ApiException.conflict("LINKEDIN_TAKEN", "LinkedIn profile already registered");

        Instant now = Instant.now(clock);
        User u = new User();
        u.setRole(role);
        u.setEmail(email);
        u.setPasswordHash(passwordHash);
        u.setGoogleSub(googleSub);
        u.setPhone(phone);
        u.setLinkedinUrl(linkedin);
        u.setLocale(locale == null ? "ar" : locale);
        u.setCreatedAt(now);
        users.save(u);

        if (role == Role.CANDIDATE) {
            CandidateProfile p = new CandidateProfile();
            p.setUserId(u.getId());
            p.setFullName(fullName.trim());
            p.setPointsBalance(settings.getInt(SettingKey.DAILY_POINTS));
            p.setPointsResetAt(now);
            candidates.save(p);
        } else {
            ReferrerProfile p = new ReferrerProfile();
            p.setUserId(u.getId());
            p.setFullName(fullName.trim());
            referrers.save(p);
        }
        return u;
    }

    private static boolean isBlank(String s) { return s == null || s.isBlank(); }

    @Transactional
    public TokenResponse login(LoginRequest r, String clientIp) {
        String email = Normalizers.email(r.email());
        rateLimiter.check("login:" + email, 10, Duration.ofMinutes(15));
        rateLimiter.check("login-ip:" + clientIp, 50, Duration.ofMinutes(15));
        User u = users.findByEmailIgnoreCase(email)
                .filter(x -> x.getPasswordHash() != null && encoder.matches(r.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Wrong email or password"));
        requireActive(u);
        return issueTokens(u);
    }

    /** Refresh tokens rotate: the old one is revoked on every use. */
    @Transactional
    public TokenResponse refresh(String refreshToken) {
        RefreshToken t = refreshTokens.findByTokenHash(Hashing.sha256(refreshToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Invalid refresh token"));
        if (t.isRevoked()) {
            // Reuse of a rotated token: assume theft, kill every session of that user.
            refreshTokens.revokeAllForUser(t.getUserId());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Invalid refresh token");
        }
        if (t.getExpiresAt().isBefore(Instant.now(clock))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token expired");
        }
        t.setRevoked(true);
        User u = users.findById(t.getUserId()).orElseThrow(() -> ApiException.notFound("User"));
        requireActive(u);
        return issueTokens(u);
    }

    @Transactional
    public void logout(Long userId) {
        refreshTokens.revokeAllForUser(userId);
    }

    @Transactional
    public void logoutByRefreshToken(String refreshToken) {
        refreshTokens.findByTokenHash(Hashing.sha256(refreshToken)).ifPresent(t -> refreshTokens.revokeAllForUser(t.getUserId()));
    }

    @Transactional
    public void sendPhoneOtp(Long userId) {
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        if (u.getPhone() == null) throw ApiException.badRequest("NO_PHONE", "No phone number on this account");
        if (u.isPhoneVerified()) throw ApiException.badRequest("PHONE_ALREADY_VERIFIED", "Phone already verified");
        rateLimiter.check("otp:" + userId, 3, Duration.ofMinutes(10));
        rateLimiter.check("otp-day:" + userId, 10, Duration.ofDays(1));
        String code = Hashing.sixDigitCode();
        Instant now = Instant.now(clock);
        PhoneOtp otp = new PhoneOtp();
        otp.setUserId(userId);
        otp.setPhone(u.getPhone());
        otp.setCodeHash(Hashing.sha256(userId + ":" + code));
        otp.setCreatedAt(now);
        otp.setExpiresAt(now.plus(Duration.ofMinutes(settings.getInt(SettingKey.PHONE_OTP_TTL_MINUTES))));
        otps.save(otp);
        sms.send(u.getPhone(), "Your verification code is " + code);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public MeResponse verifyPhone(Long userId, String code) {
        PhoneOtp otp = otps.findFirstByUserIdAndConsumedFalseOrderByCreatedAtDesc(userId)
                .orElseThrow(() -> ApiException.badRequest("OTP_NOT_FOUND", "Request a new code"));
        if (otp.getExpiresAt().isBefore(Instant.now(clock)) || otp.getAttempts() >= MAX_OTP_ATTEMPTS) {
            throw ApiException.badRequest("OTP_EXPIRED", "Code expired, request a new one");
        }
        otp.setAttempts(otp.getAttempts() + 1);
        if (!otp.getCodeHash().equals(Hashing.sha256(userId + ":" + code))) {
            throw ApiException.badRequest("OTP_INVALID", "Wrong code");
        }
        otp.setConsumed(true);
        User u = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        u.setPhoneVerified(true);
        return MeResponse.of(u);
    }

    public MeResponse me(Long userId) {
        return MeResponse.of(users.findById(userId).orElseThrow(() -> ApiException.notFound("User")));
    }

    private void requireActive(User u) {
        if (u.getStatus() == User.Status.BLOCKED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_BLOCKED", "This account has been blocked");
        }
    }

    private TokenResponse issueTokens(User u) {
        String raw = Hashing.randomToken();
        Instant now = Instant.now(clock);
        RefreshToken t = new RefreshToken();
        t.setUserId(u.getId());
        t.setTokenHash(Hashing.sha256(raw));
        t.setCreatedAt(now);
        t.setExpiresAt(now.plus(refreshTtl));
        refreshTokens.save(t);
        return new TokenResponse(jwt.issueAccessToken(u.getId(), u.getRole()), raw, jwt.accessTtlSeconds(), MeResponse.of(u));
    }
}
