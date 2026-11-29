package com.insider.referral.user;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "phone_otps")
@Getter @Setter @NoArgsConstructor
public class PhoneOtp {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private String phone;
    private String codeHash;
    private int attempts;
    private boolean consumed;
    private Instant expiresAt;
    private Instant createdAt;
}
