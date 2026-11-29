package com.insider.referral.verification;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "verification_requests")
@Getter @Setter @NoArgsConstructor
public class VerificationRequest {
    public enum Status { PENDING, APPROVED, REJECTED, SUPERSEDED }
    /** LINKEDIN_OTP now; WORK_EMAIL_OTP reserved for the future "Verified Employee" badge. */
    public enum Type { LINKEDIN_OTP, WORK_EMAIL_OTP }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    @Enumerated(EnumType.STRING)
    private Type type = Type.LINKEDIN_OTP;
    private String otp;
    private String linkedinUrl;
    private Long companyId;
    private String roleTitle;
    @Enumerated(EnumType.STRING)
    private Status status;
    private Long adminId;
    private String reason;
    private Instant expiresAt;
    private Instant createdAt;
    private Instant decidedAt;
}
