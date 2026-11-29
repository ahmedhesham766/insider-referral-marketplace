package com.insider.referral.notification;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** FCM registration token of a mobile install (Android / iOS). */
@Entity
@Table(name = "device_tokens")
@Getter @Setter @NoArgsConstructor
public class DeviceToken {
    public enum Platform { ANDROID, IOS, WEB }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private String token;
    @Enumerated(EnumType.STRING)
    private Platform platform;
    private Instant createdAt;
}
