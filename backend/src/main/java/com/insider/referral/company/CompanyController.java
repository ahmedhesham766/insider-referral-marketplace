package com.insider.referral.company;

import java.util.List;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {
    /** {@code approved}: false while an admin hasn't checked a company someone added. */
    /** industry: the company's usual industry (pre-filled when posting), or null. */
    public record CompanyDto(Long id, String name, boolean approved, com.insider.referral.taxonomy.TaxonomyService.Label industry) {}

    private final CompanyService companies;
    private final com.insider.referral.taxonomy.TaxonomyService taxonomy;

    public CompanyController(CompanyService companies, com.insider.referral.taxonomy.TaxonomyService taxonomy) {
        this.companies = companies;
        this.taxonomy = taxonomy;
    }

    private CompanyDto dto(Company c) {
        return new CompanyDto(c.getId(), c.getName(), c.getStatus() == Company.Status.APPROVED, taxonomy.industry(c.getIndustryId()));
    }

    @GetMapping("/{id}")
    public CompanyDto get(@PathVariable Long id) {
        return dto(companies.get(id));
    }

    /** ?q=nok -> "Nokia" (any case). Without q: all approved companies. */
    @GetMapping
    public List<CompanyDto> search(@RequestParam(required = false) String q) {
        return companies.search(q).stream().map(this::dto).toList();
    }
}
