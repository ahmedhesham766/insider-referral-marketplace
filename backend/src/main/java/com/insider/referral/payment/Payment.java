package com.insider.referral.payment;

import java.math.BigDecimal;
import java.time.Instant;

import com.insider.referral.profile.ReferrerProfile.PayoutMode;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One payment per request (spec 8). Flow:
 * DUE -> MARKED_PAID (candidate uploaded the transfer screenshot) -> CONFIRMED
 * (referrer in Direct mode, admin in Via-platform mode) -> PAYOUT_SENT (Via-platform only).
 */
@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor
public class Payment {
    public enum Status { DUE, MARKED_PAID, CONFIRMED, PAYOUT_SENT }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requestId;
    @Enumerated(EnumType.STRING)
    private PayoutMode mode;
    private BigDecimal amount;
    private BigDecimal commissionPct;
    private BigDecimal commissionAmount;
    private Long payerId;
    /** Always the referrer: in Via-platform mode the money passes through the platform first. */
    private Long payeeId;
    @Enumerated(EnumType.STRING)
    private Status status;
    private String payoutReference;
    private Long confirmedBy;
    private Instant dueAt;
    private Instant paidMarkedAt;
    private Instant confirmedAt;
    private Instant payoutAt;
    private Instant createdAt;
    private Instant lastReminderAt;
    private int reminderCount;
    private String provider;

    public BigDecimal referrerNet() { return amount.subtract(commissionAmount); }
}
