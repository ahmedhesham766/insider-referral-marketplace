package com.insider.referral.company;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insider.referral.common.ApiException;

@Service
public class CompanyService {
    private final CompanyRepository repo;
    private final Clock clock;

    public CompanyService(CompanyRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    /** "  NOKIA  Egypt " -> "nokia egypt": the same company whatever the case or spacing. */
    public static String key(String name) {
        return name.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    static String clean(String name) {
        return name.trim().replaceAll("\\s+", " ");
    }

    /** The existing company with this name (any case), or a new one waiting for an admin. */
    @Transactional
    public Company findOrCreate(String name, Long createdBy) {
        if (name == null || name.isBlank()) throw ApiException.badRequest("COMPANY_REQUIRED", "Company is required");
        if (clean(name).length() > 120) throw ApiException.badRequest("COMPANY_NAME_TOO_LONG", "Company name is too long");
        String k = key(name);
        return repo.findByNameKey(k).orElseGet(() -> {
            Company c = new Company();
            c.setName(clean(name));
            c.setNameKey(k);
            c.setStatus(Company.Status.PENDING);
            c.setCreatedBy(createdBy);
            c.setCreatedAt(Instant.now(clock));
            return repo.save(c);
        });
    }

    public Company findOrCreate(String name) { return findOrCreate(name, null); }

    public Company get(Long id) {
        return repo.findById(id).orElseThrow(() -> ApiException.notFound("Company"));
    }

    /**
     * With text: up to 10 companies whose name contains it, ignoring case ("nokia" finds "Nokia"), names that
     * start with it first, including ones still waiting for approval (so nobody adds a duplicate).
     * Without text: every approved company (for filters).
     */
    public List<Company> search(String q) {
        if (q == null || q.isBlank()) return repo.findByStatusOrderByName(Company.Status.APPROVED, PageRequest.of(0, 500));
        return repo.search(key(q), PageRequest.of(0, 10));
    }

    @Transactional
    public Company approve(Long id) {
        Company c = get(id);
        c.setStatus(Company.Status.APPROVED);
        return c;
    }

    /** Fix the name (spelling, capitals). Can't take the name of another company. */
    @Transactional
    public Company rename(Long id, String name) {
        if (name == null || name.isBlank()) throw ApiException.badRequest("COMPANY_REQUIRED", "Company is required");
        if (clean(name).length() > 120) throw ApiException.badRequest("COMPANY_NAME_TOO_LONG", "Company name is too long");
        Company c = get(id);
        String k = key(name);
        repo.findByNameKey(k).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw ApiException.conflict("COMPANY_EXISTS", "Another company already has this name");
        });
        c.setName(clean(name));
        c.setNameKey(k);
        return c;
    }
}
