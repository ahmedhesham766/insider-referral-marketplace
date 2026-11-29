package com.insider.referral.profile;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "candidate_profiles")
@Getter @Setter @NoArgsConstructor
public class CandidateProfile {
    @Id
    private Long userId;
    private String fullName;
    private Long defaultCvFileId;
    private int pointsBalance;
    private Instant pointsResetAt;
}
