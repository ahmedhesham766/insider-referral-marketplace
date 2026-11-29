package com.insider.referral.opportunity;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "opportunities")
@Getter @Setter @NoArgsConstructor
public class Opportunity {
    public enum Status { OPEN, CLOSED, DELETED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long companyId;
    private Long createdBy;
    private String title;
    private String jobLink;
    private String jobExternalId;
    private String roleCategory;
    private String seniority;
    private String location;
    private String description;
    @Enumerated(EnumType.STRING)
    private Status status = Status.OPEN;
    private Instant createdAt;
}
