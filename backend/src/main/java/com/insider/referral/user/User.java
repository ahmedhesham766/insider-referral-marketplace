package com.insider.referral.user;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor
public class User {
    public enum Status { ACTIVE, BLOCKED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Role role;

    private String email;
    private String passwordHash;
    private String googleSub;
    private String linkedinUrl;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    /** The app is English only; kept for the existing column. */
    private String locale = "en";
    private Instant createdAt;
    private Instant blockedAt;
    private String blockedReason;
}
