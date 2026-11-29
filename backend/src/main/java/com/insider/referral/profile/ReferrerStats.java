package com.insider.referral.profile;

/** Track record, e.g. "35 referrals · 22 reached interview · 4.8 stars" (spec 4.3, 9). */
public record ReferrerStats(
        long requestsAccepted,
        long referralsSent,
        long reachedInterview,
        Double interviewRate,
        Double averageRating,
        long ratingCount,
        long expiredWithoutAction,
        Long avgResponseMinutes) {

    public static final ReferrerStats EMPTY = new ReferrerStats(0, 0, 0, null, null, 0, 0, null);
}
