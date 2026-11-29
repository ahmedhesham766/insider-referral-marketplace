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
    private String phone;
    private boolean phoneVerified;
    private String linkedinUrl;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    private String locale = "ar";
    private Instant createdAt;
    private Instant blockedAt;
    private String blockedReason;
}
