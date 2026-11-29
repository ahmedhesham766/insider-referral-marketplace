package com.insider.referral.profile;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "referrer_profiles")
@Getter @Setter @NoArgsConstructor
public class ReferrerProfile {
    public enum DisplayMode { PUBLIC, ANONYMOUS }
    public enum VerificationStatus { UNVERIFIED, PENDING_VERIFICATION, VERIFIED, VERIFICATION_REJECTED }
    public enum PayoutMode { DIRECT, PLATFORM }

    @Id
    private Long userId;
    private String fullName;
    private Long photoFileId;
    private Long companyId;
    private String roleTitle;

    @Enumerated(EnumType.STRING)
    private DisplayMode displayMode = DisplayMode.PUBLIC;

    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus = VerificationStatus.UNVERIFIED;

    /** Reserved for the future "Verified Employee" work-email badge. */
    private String workEmail;
    private boolean workEmailVerified;

    @Enumerated(EnumType.STRING)
    private PayoutMode payoutMode = PayoutMode.DIRECT;

    private String instapayNumber;

    public boolean isVerified() { return verificationStatus == VerificationStatus.VERIFIED; }
}
