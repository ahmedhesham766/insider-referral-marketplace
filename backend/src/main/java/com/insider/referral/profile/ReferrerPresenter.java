package com.insider.referral.profile;

import java.util.List;

import org.springframework.stereotype.Component;

import com.insider.referral.company.CompanyRepository;
import com.insider.referral.request.RatingRepository;
import com.insider.referral.request.ReferralRequestRepository;
import com.insider.referral.user.UserRepository;

/** Builds {@link PublicReferrerView}s with live stats and the latest written reviews. */
@Component
public class ReferrerPresenter {
    private final ReferrerProfileRepository profiles;
    private final CompanyRepository companies;
    private final UserRepository users;
    private final ReferralRequestRepository requests;
    private final RatingRepository ratings;

    public ReferrerPresenter(ReferrerProfileRepository profiles, CompanyRepository companies, UserRepository users,
                             ReferralRequestRepository requests, RatingRepository ratings) {
        this.profiles = profiles;
        this.companies = companies;
        this.users = users;
        this.requests = requests;
        this.ratings = ratings;
    }

    public PublicReferrerView present(Long referrerId) {
        ReferrerProfile p = profiles.findById(referrerId).orElseThrow();
        String company = p.getCompanyId() == null ? null
                : companies.findById(p.getCompanyId()).map(c -> c.getName()).orElse(null);
        String linkedin = users.findById(referrerId).map(u -> u.getLinkedinUrl()).orElse(null);
        return PublicReferrerView.of(p, company, linkedin == null ? null : "https://www." + linkedin, stats(referrerId),
                reviews(referrerId));
    }

    public List<PublicReferrerView.Review> reviews(Long referrerId) {
        return ratings.findTop3ByToUserAndCommentIsNotNullOrderByCreatedAtDesc(referrerId).stream()
                .map(r -> new PublicReferrerView.Review(r.getStars(), r.getComment(), r.getCreatedAt()))
                .toList();
    }

    public ReferrerStats stats(Long referrerId) {
        var row = requests.referrerStats(referrerId);
        if (row == null) return ReferrerStats.EMPTY;
        Double rate = row.getReferred() == 0 ? null : (double) row.getInterviews() / row.getReferred();
        Long respMin = row.getAvgResponseSeconds() == null ? null : Math.round(row.getAvgResponseSeconds() / 60);
        return new ReferrerStats(row.getAccepted(), row.getReferred(), row.getInterviews(), rate,
                requests.averageRating(referrerId), requests.ratingCount(referrerId), row.getExpiredByReferrer(), respMin);
    }
}
