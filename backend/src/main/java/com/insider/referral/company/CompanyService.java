package com.insider.referral.company;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insider.referral.common.ApiException;

@Service
public class CompanyService {
    private final CompanyRepository repo;

    public CompanyService(CompanyRepository repo) { this.repo = repo; }

    public static String key(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    @Transactional
    public Company findOrCreate(String name) {
        if (name == null || name.isBlank()) throw ApiException.badRequest("COMPANY_REQUIRED", "Company is required");
        String k = key(name);
        return repo.findByNameKey(k).orElseGet(() -> {
            Company c = new Company();
            c.setName(name.trim().replaceAll("\\s+", " "));
            c.setNameKey(k);
            return repo.save(c);
        });
    }

    public Company get(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Company"));
    }

    public List<Company> search(String q) {
        return repo.findByNameKeyContainingOrderByName(q == null ? "" : key(q), PageRequest.of(0, 20));
    }
}
