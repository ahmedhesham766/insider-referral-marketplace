package com.insider.referral.user;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "blacklist")
@Getter @Setter @NoArgsConstructor
public class BlacklistEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String phone;
    private String linkedinUrl;
    private String reason;
    private Long userId;
    private Instant createdAt;
}
