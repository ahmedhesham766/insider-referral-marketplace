package com.insider.referral.company;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "companies")
@Getter @Setter @NoArgsConstructor
public class Company {
    /** Companies added by users wait for an admin, who approves them or fixes the name. */
    public enum Status { PENDING, APPROVED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    /** Lower-cased, single-spaced name: "Nokia", "nokia" and " NOKIA " are the same company. */
    private String nameKey;
    private String linkedinUrl;
    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDING;
    private Long createdBy;
    /** Default industry for this company's posts (set by the admin, or by the first post). */
    private Long industryId;
    private Instant createdAt;
}
