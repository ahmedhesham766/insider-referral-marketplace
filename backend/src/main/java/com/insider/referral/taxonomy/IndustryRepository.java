package com.insider.referral.taxonomy;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IndustryRepository extends JpaRepository<Industry, Long> {
    boolean existsByCode(String code);
    boolean existsByNameIgnoreCase(String name);
}
