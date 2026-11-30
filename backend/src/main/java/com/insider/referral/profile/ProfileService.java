package com.insider.referral.profile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insider.referral.common.ApiException;
import com.insider.referral.company.CompanyRepository;
import com.insider.referral.file.FileService;
import com.insider.referral.file.StoredFile;
import com.insider.referral.profile.ProfileDtos.*;
import com.insider.referral.request.PointsService;
import com.insider.referral.settings.SettingKey;
import com.insider.referral.settings.SettingsService;

@Service
public class ProfileService {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final CandidateProfileRepository candidates;
    private final CandidateInterestRepository interests;
    private final ReferrerProfileRepository referrers;
    private final CompanyRepository companies;
    private final FileService files;
    private final PointsService points;
    private final ReferrerPresenter presenter;
    private final SettingsService settings;

    /** Enough for "Backend", "AI", "Data" and a couple more; keeps the request picker short. */
    static final int MAX_CVS = 5;

    private final CandidateCvRepository cvs;
    private final java.time.Clock clock;

    public ProfileService(CandidateProfileRepository candidates, CandidateInterestRepository interests,
                          ReferrerProfileRepository referrers, CompanyRepository companies, FileService files,
                          PointsService points, ReferrerPresenter presenter, SettingsService settings,
                          CandidateCvRepository cvs, java.time.Clock clock) {
        this.cvs = cvs;
        this.clock = clock;
        this.candidates = candidates;
        this.interests = interests;
        this.referrers = referrers;
        this.companies = companies;
        this.files = files;
        this.points = points;
        this.presenter = presenter;
        this.settings = settings;
    }

    // ---- candidate ----

    @Transactional
    public CandidateProfileDto candidate(Long userId) {
        int balance = points.balance(userId).balance();
        CandidateProfile p = candidates.findById(userId).orElseThrow(() -> ApiException.notFound("Candidate profile"));
        return new CandidateProfileDto(p.getUserId(), p.getFullName(), balance, cvs(userId));
    }

    @Transactional
    public CandidateProfileDto updateCandidate(Long userId, UpdateCandidateProfile body) {
        CandidateProfile p = candidates.findById(userId).orElseThrow(() -> ApiException.notFound("Candidate profile"));
        if (body.fullName() != null) p.setFullName(body.fullName().trim());
        return candidate(userId);
    }

    // ---- CV links ----

    public List<CvDto> cvs(Long userId) {
        return cvs.findByUserIdOrderByIdAsc(userId).stream().map(ProfileService::toDto).toList();
    }

    @Transactional
    public CvDto addCv(Long userId, SaveCv body) {
        if (cvs.countByUserId(userId) >= MAX_CVS) {
            throw ApiException.conflict("CV_LIMIT", "You can keep up to " + MAX_CVS + " CV links");
        }
        CandidateCv cv = new CandidateCv();
        cv.setUserId(userId);
        cv.setLabel(body.label().trim());
        cv.setUrl(cvUrl(body.url()));
        cv.setCreatedAt(java.time.Instant.now(clock));
        return toDto(cvs.save(cv));
    }

    @Transactional
    public CvDto updateCv(Long userId, Long cvId, SaveCv body) {
        CandidateCv cv = cvs.findByIdAndUserId(cvId, userId).orElseThrow(() -> ApiException.notFound("CV"));
        cv.setLabel(body.label().trim());
        cv.setUrl(cvUrl(body.url()));
        return toDto(cv);
    }

    /** Requests already sent keep the name and link they were sent with. */
    @Transactional
    public void deleteCv(Long userId, Long cvId) {
        CandidateCv cv = cvs.findByIdAndUserId(cvId, userId).orElseThrow(() -> ApiException.notFound("CV"));
        cvs.delete(cv);
    }

    /** A full https link (Google Drive, OneDrive, Dropbox, a personal site…). Anything else is refused. */
    static String cvUrl(String raw) {
        String url = raw == null ? "" : raw.trim();
        if (!url.matches("(?i)^https://[a-z0-9.-]+\\.[a-z]{2,}(?::\\d+)?(?:[/?#]\\S*)?$")) {
            throw ApiException.badRequest("INVALID_CV_URL", "Use a full https:// link, for example a Google Drive share link");
        }
        return url;
    }

    private static CvDto toDto(CandidateCv cv) {
        return new CvDto(cv.getId(), cv.getLabel(), cv.getUrl(), cv.getCreatedAt());
    }

    public List<InterestDto> interests(Long userId) {
        return interests.findByUserId(userId).stream()
                .map(i -> new InterestDto(i.getRoleCategory(), i.getCompanyId(), i.getSeniority(), i.getLocation()))
                .toList();
    }

    @Transactional
    public List<InterestDto> replaceInterests(Long userId, List<InterestDto> list) {
        interests.deleteByUserId(userId);
        for (InterestDto d : list) {
            if (d.roleCategory() == null && d.companyId() == null) {
                throw ApiException.badRequest("INTEREST_EMPTY", "Each interest needs a role category or a company");
            }
            if (d.companyId() != null && !companies.existsById(d.companyId())) throw ApiException.notFound("Company");
            CandidateInterest i = new CandidateInterest();
            i.setUserId(userId);
            i.setRoleCategory(d.roleCategory());
            i.setCompanyId(d.companyId());
            i.setSeniority(d.seniority());
            i.setLocation(d.location());
            interests.save(i);
        }
        return interests(userId);
    }

    // ---- referrer ----

    public ReferrerProfileDto referrer(Long userId) {
        ReferrerProfile p = referrers.findById(userId).orElseThrow(() -> ApiException.notFound("Referrer profile"));
        String company = p.getCompanyId() == null ? null
                : companies.findById(p.getCompanyId()).map(c -> c.getName()).orElse(null);
        return new ReferrerProfileDto(p.getUserId(), p.getFullName(), p.getPhotoFileId(), p.getCompanyId(), company,
                p.getRoleTitle(), p.getDisplayMode(), p.getVerificationStatus(), p.getPayoutMode(),
                p.getInstapayNumber(), presenter.stats(userId));
    }

    /** Company and role change only through re-verification (VerificationService). */
    @Transactional
    public ReferrerProfileDto updateReferrer(Long userId, UpdateReferrerProfile body) {
        ReferrerProfile p = referrers.findById(userId).orElseThrow(() -> ApiException.notFound("Referrer profile"));
        if (body.fullName() != null) p.setFullName(body.fullName().trim());
        if (body.photoFileId() != null) {
            files.requireOwned(body.photoFileId(), userId, StoredFile.Purpose.PHOTO);
            p.setPhotoFileId(body.photoFileId());
        }
        if (body.displayMode() != null) p.setDisplayMode(body.displayMode());
        if (body.instapayNumber() != null) p.setInstapayNumber(body.instapayNumber());
        // Payout mode change applies to future requests only: it is locked per request at ACCEPTED.
        if (body.payoutMode() != null) p.setPayoutMode(body.payoutMode());
        if (p.getPayoutMode() == ReferrerProfile.PayoutMode.DIRECT && (p.getInstapayNumber() == null || p.getInstapayNumber().isBlank())) {
            throw ApiException.badRequest("INSTAPAY_REQUIRED", "Direct payout needs an InstaPay number");
        }
        return referrer(userId);
    }

    /** Spec 8: show the referrer the net amount before they choose the payout mode. */
    public PayoutPreview payoutPreview(BigDecimal price) {
        BigDecimal p = price == null ? settings.getDecimal(SettingKey.DEFAULT_OFFER_PRICE) : price;
        BigDecimal direct = settings.getDecimal(SettingKey.COMMISSION_DIRECT_PCT);
        BigDecimal platform = settings.getDecimal(SettingKey.COMMISSION_PLATFORM_PCT);
        return new PayoutPreview(p, direct, net(p, direct), platform, net(p, platform));
    }

    public static BigDecimal net(BigDecimal price, BigDecimal pct) {
        return price.subtract(price.multiply(pct).divide(HUNDRED, 2, RoundingMode.HALF_UP)).setScale(2, RoundingMode.HALF_UP);
    }
}
