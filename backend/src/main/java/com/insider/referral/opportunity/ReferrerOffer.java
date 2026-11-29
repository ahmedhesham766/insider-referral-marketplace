package com.insider.referral.opportunity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** One referrer's offer to refer for an opportunity (one Opportunity -> many offers, spec 4.2). */
@Entity
@Table(name = "referrer_offers")
@Getter @Setter @NoArgsConstructor
public class ReferrerOffer {
    public enum Status { OPEN, FULL, CLEARED, DELETED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long opportunityId;
    private Long referrerId;
    private BigDecimal price;
    private int capacity;
    private int acceptedCount;
    @Enumerated(EnumType.STRING)
    private Status status = Status.OPEN;
    private Instant createdAt;

    public int remaining() { return Math.max(0, capacity - acceptedCount); }

    /** Keeps OPEN/FULL in step with capacity (spec 6.1: auto-close at capacity). */
    public void syncCapacityStatus() {
        if (status == Status.OPEN && acceptedCount >= capacity) status = Status.FULL;
        else if (status == Status.FULL && acceptedCount < capacity) status = Status.OPEN;
    }
}
