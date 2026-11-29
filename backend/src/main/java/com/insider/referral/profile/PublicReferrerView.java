package com.insider.referral.profile;

/**
 * The ONLY shape in which a referrer is shown to candidates (spec 3.3, 13).
 * Anonymous referrers: no name, no photo, no LinkedIn, and never the user id.
 * Built exclusively through {@link #of} so the rule lives in one tested place.
 */
public record PublicReferrerView(
        String displayName,
        boolean anonymous,
        String companyName,
        String roleTitle,
        Long photoFileId,
        String linkedinUrl,
        boolean verifiedProfile,
        boolean verifiedEmployee,
        ReferrerStats stats) {

    public static PublicReferrerView of(ReferrerProfile p, String companyName, String linkedinUrl, ReferrerStats stats) {
        boolean anon = p.getDisplayMode() == ReferrerProfile.DisplayMode.ANONYMOUS;
        String role = p.getRoleTitle() == null ? "Employee" : p.getRoleTitle();
        return new PublicReferrerView(
                anon ? "Anonymous " + role : p.getFullName(),
                anon,
                companyName,
                role,
                anon ? null : p.getPhotoFileId(),
                anon ? null : linkedinUrl,
                p.isVerified(),
                p.isWorkEmailVerified(),
                stats);
    }
}
