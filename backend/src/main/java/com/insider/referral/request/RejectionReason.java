package com.insider.referral.request;

/** Spec 6.3. */
public enum RejectionReason {
    CV_NOT_MATCH(false),
    ROLE_NOT_APPLICABLE(false),
    CV_NEEDS_IMPROVEMENT(true),
    OTHER(true);

    private final boolean textRequired;

    RejectionReason(boolean textRequired) { this.textRequired = textRequired; }

    public boolean textRequired() { return textRequired; }
}
