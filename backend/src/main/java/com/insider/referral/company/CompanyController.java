package com.insider.referral.company;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {
    public record CompanyDto(Long id, String name) {
        static CompanyDto of(Company c) { return new CompanyDto(c.getId(), c.getName()); }
    }

    private final CompanyService companies;

    public CompanyController(CompanyService companies) { this.companies = companies; }

    @GetMapping
    public List<CompanyDto> search(@RequestParam(required = false) String q) {
        return companies.search(q).stream().map(CompanyDto::of).toList();
    }
}
