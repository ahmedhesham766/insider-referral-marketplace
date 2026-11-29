package com.insider.referral.report;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.report.ReportService.*;
import com.insider.referral.request.ReferralRequestService.Actor;
import com.insider.referral.security.AuthPrincipal;
import com.insider.referral.user.Role;

@RestController
@RequestMapping("/api/v1")
public class ReportController {
    public record DisputeBody(String description) {}

    private final ReportService reports;

    public ReportController(ReportService reports) { this.reports = reports; }

    @PostMapping("/requests/{id}/reports")
    @PreAuthorize("hasAnyRole('CANDIDATE','REFERRER')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportDto create(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id, @RequestBody CreateReport body) {
        Actor actor = me.role() == Role.CANDIDATE ? Actor.candidate(me.id()) : Actor.referrer(me.id());
        return reports.create(actor, id, body);
    }

    @PostMapping("/requests/{id}/interview/dispute")
    @PreAuthorize("hasRole('CANDIDATE')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportDto disputeInterview(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                      @RequestBody(required = false) DisputeBody body) {
        return reports.disputeInterview(me.id(), id, body == null ? null : body.description());
    }

    @GetMapping("/admin/reports")
    public List<ReportDto> queue(@RequestParam(defaultValue = "OPEN") Report.Status status,
                                 @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return reports.queue(status, page, size);
    }

    @GetMapping("/admin/reports/{id}")
    public ReportCase caseFile(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return reports.caseFile(me.id(), id);
    }

    @PostMapping("/admin/reports/{id}/resolve")
    public ReportDto resolve(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id, @RequestBody Resolve body) {
        return reports.resolve(me.id(), id, body);
    }
}
