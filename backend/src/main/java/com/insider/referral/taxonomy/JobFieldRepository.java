package com.insider.referral.taxonomy;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JobFieldRepository extends JpaRepository<JobField, Long> {
    boolean existsByCode(String code);
    boolean existsByNameIgnoreCase(String name);
}
