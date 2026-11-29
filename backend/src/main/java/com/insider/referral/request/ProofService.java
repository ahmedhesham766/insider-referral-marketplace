package com.insider.referral.request;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insider.referral.common.ApiException;
import com.insider.referral.file.FileService;
import com.insider.referral.file.StoredFile;
import com.insider.referral.notification.NotificationService;
import com.insider.referral.notification.NotificationType;
import com.insider.referral.request.ReferralRequestService.Actor;

/** Spec 6.6: proofs for referral, interview, payment and commission. */
@Service
public class ProofService {
    public record ProofDto(Long id, Proof.Type type, ActorType uploadedByRole, boolean mine, Long fileId, Instant createdAt) {}

    private static final Set<RequestStatus> REFERRED_OR_LATER = EnumSet.of(RequestStatus.REFERRED,
            RequestStatus.INTERVIEW_SCHEDULED, RequestStatus.PAID, RequestStatus.COMPLETED, RequestStatus.NOT_SELECTED);
    private static final Set<RequestStatus> INTERVIEW_OR_LATER =
            EnumSet.of(RequestStatus.INTERVIEW_SCHEDULED, RequestStatus.PAID, RequestStatus.COMPLETED);

    private final ProofRepository proofs;
    private final ReferralRequestRepository requests;
    private final FileService files;
    private final NotificationService notifications;
    private final Clock clock;

    public ProofService(ProofRepository proofs, ReferralRequestRepository requests, FileService files,
                        NotificationService notifications, Clock clock) {
        this.proofs = proofs;
        this.requests = requests;
        this.files = files;
        this.notifications = notifications;
        this.clock = clock;
    }

    /** Public entry point for REFERRAL / INTERVIEW proofs. PAYMENT and COMMISSION go through the payment flow. */
    @Transactional
    public ProofDto add(Actor actor, Long requestId, Proof.Type type, Long fileId) {
        if (type == Proof.Type.PAYMENT || type == Proof.Type.COMMISSION) {
            throw ApiException.badRequest("USE_PAYMENT_FLOW", "Attach payment proofs from the payment screen");
        }
        ReferralRequest r = party(actor, requestId);
        Set<RequestStatus> allowed = type == Proof.Type.REFERRAL ? REFERRED_OR_LATER : INTERVIEW_OR_LATER;
        if (!allowed.contains(r.getStatus())) {
            throw ApiException.conflict("PROOF_NOT_APPLICABLE", "This proof doesn't fit the request's current step");
        }
        return toDto(record(r, actor.userId(), type, fileId), r, actor.userId());
    }

    /** Used by the request and payment services once they've checked the step themselves. */
    @Transactional
    public Proof record(ReferralRequest r, Long uploaderId, Proof.Type type, Long fileId) {
        files.requireOwned(fileId, uploaderId, StoredFile.Purpose.PROOF);
        Proof p = new Proof();
        p.setRequestId(r.getId());
        p.setUploadedBy(uploaderId);
        p.setType(type);
        p.setFileId(fileId);
        p.setCreatedAt(Instant.now(clock));
        proofs.save(p);
        // Commission proofs are between the referrer and the platform only.
        if (type != Proof.Type.COMMISSION) {
            Long other = uploaderId.equals(r.getCandidateId()) ? r.getReferrerId() : r.getCandidateId();
            notifications.notify(other, NotificationType.NEW_PROOF,
                    Map.of("requestId", r.getId(), "proofType", type.name(), "link", "/requests/" + r.getId()));
        }
        return p;
    }

    public List<ProofDto> list(Actor actor, Long requestId) {
        ReferralRequest r = actor.type() == ActorType.ADMIN
                ? requests.findById(requestId).orElseThrow(() -> ApiException.notFound("Request"))
                : party(actor, requestId);
        boolean candidate = actor.type() == ActorType.CANDIDATE;
        return proofs.findByRequestIdOrderByCreatedAtAsc(requestId).stream()
                // The referrer's commission transfer could identify an anonymous referrer: never show it to the candidate.
                .filter(p -> !(candidate && p.getType() == Proof.Type.COMMISSION))
                .map(p -> toDto(p, r, actor.userId())).toList();
    }

    private ReferralRequest party(Actor actor, Long requestId) {
        ReferralRequest r = requests.findById(requestId).orElseThrow(() -> ApiException.notFound("Request"));
        boolean party = actor.userId() != null
                && (actor.userId().equals(r.getCandidateId()) || actor.userId().equals(r.getReferrerId()));
        if (!party) throw ApiException.notFound("Request");
        return r;
    }

    private static ProofDto toDto(Proof p, ReferralRequest r, Long viewer) {
        ActorType role = p.getUploadedBy().equals(r.getCandidateId()) ? ActorType.CANDIDATE : ActorType.REFERRER;
        return new ProofDto(p.getId(), p.getType(), role, p.getUploadedBy().equals(viewer), p.getFileId(), p.getCreatedAt());
    }
}
