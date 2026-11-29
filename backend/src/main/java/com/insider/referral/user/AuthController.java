package com.insider.referral.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.security.AuthPrincipal;
import com.insider.referral.user.AuthDtos.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@Valid @RequestBody RegisterRequest body) {
        return auth.register(body);
    }

    @PostMapping("/auth/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest req) {
        return auth.login(body, req.getRemoteAddr());
    }

    @PostMapping("/auth/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest body) {
        return auth.refresh(body.refreshToken());
    }

    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal AuthPrincipal me) {
        auth.logout(me.id());
    }

    @PostMapping("/auth/phone/otp")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void sendPhoneOtp(@AuthenticationPrincipal AuthPrincipal me) {
        auth.sendPhoneOtp(me.id());
    }

    @PostMapping("/auth/phone/verify")
    public MeResponse verifyPhone(@AuthenticationPrincipal AuthPrincipal me, @Valid @RequestBody VerifyPhoneRequest body) {
        return auth.verifyPhone(me.id(), body.code());
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal AuthPrincipal me) {
        return auth.me(me.id());
    }
}
