package com.insider.referral.request;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Evidence attached to a request (spec 6.6), shown to admins in disputes. */
@Entity
@Table(name = "proofs")
@Getter @Setter @NoArgsConstructor
public class Proof {
    public enum Type { REFERRAL, INTERVIEW, PAYMENT, COMMISSION }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requestId;
    private Long uploadedBy;
    @Enumerated(EnumType.STRING)
    private Type type;
    private Long fileId;
    private Instant createdAt;
}
