package com.insider.referral.opportunity;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.opportunity.OpportunityDtos.*;
import com.insider.referral.request.ReferralRequestService.Actor;
import com.insider.referral.security.AuthPrincipal;
import com.insider.referral.user.Role;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
public class OpportunityController {
    private final OpportunityService service;

    public OpportunityController(OpportunityService service) { this.service = service; }

    private static Actor actor(AuthPrincipal p) {
        return p.role() == Role.ADMIN ? Actor.admin(p.id()) : Actor.referrer(p.id());
    }

    @GetMapping("/opportunities")
    public Page<OpportunityDto> search(@RequestParam(required = false) String q,
                                       @RequestParam(required = false) Long companyId,
                                       @RequestParam(required = false) String field,
                                       @RequestParam(required = false) String specialization,
                                       @RequestParam(required = false) String industry,
                                       @RequestParam(required = false) String skill,
                                       @RequestParam(required = false) String seniority,
                                       @RequestParam(required = false) String workMode,
                                       @RequestParam(required = false) String employmentType,
                                       @RequestParam(required = false) String location,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        return service.search(new OpportunityService.Filters(q, companyId, field, specialization, industry, skill, seniority,
                workMode, employmentType, location), page, size);
    }

    @GetMapping("/opportunities/{id}")
    public OpportunityDto get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/opportunities/{id}/offers")
    public List<OfferCard> offers(@PathVariable Long id) {
        return service.offersFor(id);
    }

    @PostMapping("/opportunities")
    @PreAuthorize("hasRole('REFERRER')")
    @ResponseStatus(HttpStatus.CREATED)
    public OpportunityDto create(@AuthenticationPrincipal AuthPrincipal me, @Valid @RequestBody CreateOpportunity body) {
        return service.create(me.id(), body);
    }

    @DeleteMapping("/opportunities/{id}")
    @PreAuthorize("hasAnyRole('REFERRER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        service.deleteOpportunity(actor(me), id);
    }

    @PostMapping("/opportunities/{id}/offers")
    @PreAuthorize("hasRole('REFERRER')")
    @ResponseStatus(HttpStatus.CREATED)
    public OfferCard join(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id, @Valid @RequestBody JoinOpportunity body) {
        return service.join(me.id(), id, body);
    }

    @GetMapping("/referrer/offers")
    @PreAuthorize("hasRole('REFERRER')")
    public List<MyOffer> myOffers(@AuthenticationPrincipal AuthPrincipal me) {
        return service.myOffers(me.id());
    }

    @PatchMapping("/offers/{offerId}")
    @PreAuthorize("hasRole('REFERRER')")
    public OfferCard update(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long offerId, @Valid @RequestBody UpdateOffer body) {
        return service.updateOffer(me.id(), offerId, body);
    }

    @DeleteMapping("/offers/{offerId}")
    @PreAuthorize("hasAnyRole('REFERRER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOffer(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long offerId) {
        service.deleteOffer(actor(me), offerId);
    }
}
