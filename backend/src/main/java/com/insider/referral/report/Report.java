package com.insider.referral.report;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "reports")
@Getter @Setter @NoArgsConstructor
public class Report {
    /** Spec 7 reasons, plus INTERVIEW_DISPUTE (candidate disputes the referrer's interview claim, spec 6.7). */
    public enum Reason { DID_NOT_PAY, DID_NOT_REFER, FAKE_PROFILE, ABUSE, OTHER, INTERVIEW_DISPUTE }
    public enum Status { OPEN, DISMISSED, ACTION_TAKEN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requestId;
    private Long reporterId;
    private Long reportedId;
    @Enumerated(EnumType.STRING)
    private Reason reason;
    private String description;
    @Enumerated(EnumType.STRING)
    private Status status = Status.OPEN;
    private String resolution;
    private Long adminId;
    private Instant createdAt;
    private Instant resolvedAt;

    @ElementCollection(fetch = FetchType.EAGER) // at most 10 ids; read outside transactions by the admin queue
    @CollectionTable(name = "report_attachments", joinColumns = @JoinColumn(name = "report_id"))
    @Column(name = "file_id")
    private List<Long> attachmentFileIds = new ArrayList<>();
}
