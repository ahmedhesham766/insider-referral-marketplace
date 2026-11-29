package com.insider.referral.security;

import com.insider.referral.user.Role;

/** The authenticated caller, injected with @AuthenticationPrincipal. */
public record AuthPrincipal(Long id, Role role) {
    public boolean isAdmin() { return role == Role.ADMIN; }
}
