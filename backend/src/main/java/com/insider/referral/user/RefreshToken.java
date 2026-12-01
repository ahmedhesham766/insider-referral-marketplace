package com.insider.referral.user;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "refresh_tokens")
@Getter @Setter @NoArgsConstructor
public class RefreshToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private String tokenHash;
    private Instant expiresAt;
    private boolean revoked;
    /** Set when exchanged for a new token (not on logout); see AuthService.refresh. */
    private Instant rotatedAt;
    /** The role this session acts as (a user may hold both CANDIDATE and REFERRER). */
    @Enumerated(EnumType.STRING)
    private Role role;
    private Instant createdAt;
}
