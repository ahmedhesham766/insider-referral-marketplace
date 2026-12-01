package com.insider.referral.company;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.common.AuditService;
import com.insider.referral.opportunity.OpportunityRepository;
import com.insider.referral.profile.ReferrerProfileRepository;
import com.insider.referral.security.AuthPrincipal;

/** Companies for admins: approve the ones people added, fix names. Under /api/v1/admin -> ADMIN only. */
@RestController
@RequestMapping("/api/v1/admin/companies")
public class AdminCompanyController {
    public record AdminCompanyDto(Long id, String name, Company.Status status, Instant createdAt,
                                  long referrers, long opportunities, com.insider.referral.taxonomy.TaxonomyService.Label industry) {}

    /** Either or both: a new name; an industry code ("" clears it). */
    public record RenameCompany(String name, String industry) {}

    private final CompanyService companies;
    private final CompanyRepository repo;
    private final ReferrerProfileRepository referrers;
    private final OpportunityRepository opportunities;
    private final AuditService audit;
    private final com.insider.referral.taxonomy.TaxonomyService taxonomy;

    public AdminCompanyController(CompanyService companies, CompanyRepository repo, ReferrerProfileRepository referrers,
                                  OpportunityRepository opportunities, AuditService audit, com.insider.referral.taxonomy.TaxonomyService taxonomy) {
        this.taxonomy = taxonomy;
        this.companies = companies;
        this.repo = repo;
        this.referrers = referrers;
        this.opportunities = opportunities;
        this.audit = audit;
    }

    @GetMapping
    public List<AdminCompanyDto> list(@RequestParam(required = false) Company.Status status, @RequestParam(required = false) String q) {
        String key = q == null || q.isBlank() ? null : CompanyService.key(q);
        return repo.adminList(status, key, PageRequest.of(0, 300)).stream().map(this::toDto).toList();
    }

    @PostMapping("/{id}/approve")
    public AdminCompanyDto approve(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        Company c = companies.approve(id);
        audit.log(me.id(), "COMPANY_APPROVE", "company", id, null);
        return toDto(c);
    }

    @PutMapping("/{id}")
    public AdminCompanyDto rename(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id, @RequestBody RenameCompany body) {
        Company c = companies.get(id);
        if (body.name() != null && !body.name().equals(c.getName())) {
            String before = c.getName();
            c = companies.rename(id, body.name());
            audit.log(me.id(), "COMPANY_RENAME", "company", id, java.util.Map.of("from", before, "to", c.getName()));
        }
        if (body.industry() != null) {
            c.setIndustryId(taxonomy.industryId(body.industry()));
            c = repo.save(c);
            audit.log(me.id(), "COMPANY_INDUSTRY", "company", id, java.util.Map.of("industry", body.industry()));
        }
        return toDto(c);
    }

    private AdminCompanyDto toDto(Company c) {
        return new AdminCompanyDto(c.getId(), c.getName(), c.getStatus(), c.getCreatedAt(),
                referrers.countByCompanyId(c.getId()), opportunities.countByCompanyId(c.getId()), taxonomy.industry(c.getIndustryId()));
    }
}
