package com.insider.referral.request;

import java.util.EnumSet;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.request.ReferralRequestService.Actor;
import com.insider.referral.request.RequestDtos.*;
import com.insider.referral.security.AuthPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class RequestController {
    public record NoteBody(String note) {}

    private final ReferralRequestService service;
    private final ReferralRequestRepository requests;
    private final RequestPresenter presenter;
    private final ProofService proofs;

    public RequestController(ReferralRequestService service, ReferralRequestRepository requests, RequestPresenter presenter,
                             ProofService proofs) {
        this.proofs = proofs;
        this.service = service;
        this.requests = requests;
        this.presenter = presenter;
    }

    static Actor actor(AuthPrincipal p) {
        return switch (p.role()) {
            case CANDIDATE -> Actor.candidate(p.id());
            case REFERRER -> Actor.referrer(p.id());
            case ADMIN -> Actor.admin(p.id());
        };
    }

    @PostMapping("/requests")
    @PreAuthorize("hasRole('CANDIDATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public RequestView create(@AuthenticationPrincipal AuthPrincipal me, @Valid @RequestBody CreateRequest body) {
        return presenter.present(service.create(me.id(), body), actor(me));
    }

    /** Candidate: my requests. Referrer: incoming requests, optionally filtered by status. */
    @GetMapping("/requests")
    public List<RequestView> list(@AuthenticationPrincipal AuthPrincipal me,
                                  @RequestParam(required = false) List<RequestStatus> status,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, Math.min(size, 100));
        var result = switch (me.role()) {
            case CANDIDATE -> requests.findByCandidateIdOrderByCreatedAtDesc(me.id(), pageable);
            case REFERRER -> status == null || status.isEmpty()
                    ? requests.findByReferrerIdOrderByCreatedAtDesc(me.id(), pageable)
                    : requests.findByReferrerIdAndStatusInOrderByCreatedAtDesc(me.id(), EnumSet.copyOf(status), pageable);
            case ADMIN -> requests.findAll(pageable);
        };
        Actor a = actor(me);
        return result.stream().map(r -> presenter.present(r, a)).toList();
    }

    @GetMapping("/requests/{id}")
    public RequestView get(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return presenter.present(service.getVisible(id, actor(me)), actor(me));
    }

    @GetMapping("/requests/{id}/history")
    public List<HistoryEntry> history(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return service.history(id, actor(me));
    }

    @PostMapping("/requests/{id}/open")
    @PreAuthorize("hasRole('REFERRER')")
    public RequestView open(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return presenter.present(service.open(me.id(), id), actor(me));
    }

    @PostMapping("/requests/{id}/accept")
    @PreAuthorize("hasRole('REFERRER')")
    public RequestView accept(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return presenter.present(service.accept(me.id(), id), actor(me));
    }

    @PostMapping("/requests/{id}/reject")
    @PreAuthorize("hasRole('REFERRER')")
    public RequestView reject(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id, @Valid @RequestBody RejectRequest body) {
        return presenter.present(service.reject(me.id(), id, body), actor(me));
    }

    @PostMapping("/requests/{id}/referred")
    @PreAuthorize("hasRole('REFERRER')")
    public RequestView referred(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                @RequestBody(required = false) ProofBody body) {
        return presenter.present(service.markReferred(me.id(), id, body == null ? null : body.proofFileId()), actor(me));
    }

    public record ProofBody(Long proofFileId) {}

    public record AddProof(@jakarta.validation.constraints.NotNull Proof.Type type,
                           @jakarta.validation.constraints.NotNull Long fileId) {}

    @GetMapping("/requests/{id}/proofs")
    public List<ProofService.ProofDto> proofs(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return proofs.list(actor(me), id);
    }

    @PostMapping("/requests/{id}/proofs")
    @PreAuthorize("hasAnyRole('CANDIDATE','REFERRER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProofService.ProofDto addProof(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                          @Valid @RequestBody AddProof body) {
        return proofs.add(actor(me), id, body.type(), body.fileId());
    }

    @PostMapping("/requests/{id}/interview")
    @PreAuthorize("hasAnyRole('CANDIDATE','REFERRER')")
    public RequestView interview(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return presenter.present(service.markInterview(actor(me), id), actor(me));
    }

    @PostMapping("/requests/{id}/interview/confirm")
    @PreAuthorize("hasRole('CANDIDATE')")
    public RequestView confirmInterview(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return presenter.present(service.confirmInterview(me.id(), id), actor(me));
    }

    @PostMapping("/requests/{id}/not-selected")
    @PreAuthorize("hasRole('CANDIDATE')")
    public RequestView notSelected(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id, @RequestBody(required = false) NoteBody body) {
        return presenter.present(service.markNotSelected(me.id(), id, body == null ? null : body.note()), actor(me));
    }

    @PostMapping("/offers/{offerId}/clear")
    @PreAuthorize("hasRole('REFERRER')")
    public ClearResult clear(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long offerId) {
        return service.clearOffer(me.id(), offerId);
    }
}
