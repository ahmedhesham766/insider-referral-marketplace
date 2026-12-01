package com.insider.referral.company;

import java.util.List;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {
    /** {@code approved}: false while an admin hasn't checked a company someone added. */
    public record CompanyDto(Long id, String name, boolean approved) {
        static CompanyDto of(Company c) { return new CompanyDto(c.getId(), c.getName(), c.getStatus() == Company.Status.APPROVED); }
    }

    private final CompanyService companies;

    public CompanyController(CompanyService companies) { this.companies = companies; }

    /** ?q=nok -> "Nokia" (any case). Without q: all approved companies. */
    @GetMapping
    public List<CompanyDto> search(@RequestParam(required = false) String q) {
        return companies.search(q).stream().map(CompanyDto::of).toList();
    }
}
