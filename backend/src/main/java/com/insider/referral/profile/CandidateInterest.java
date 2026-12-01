package com.insider.referral.profile;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "candidate_interests")
@Getter @Setter @NoArgsConstructor
public class CandidateInterest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private String roleCategory;
    private Long companyId;
    private String seniority;
    private String location;
    /** A technology or keyword (Java, React, SAP…) found in the title or description. */
    private String keyword;
}
