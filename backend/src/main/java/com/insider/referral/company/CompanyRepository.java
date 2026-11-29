package com.insider.referral.company;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByNameKey(String nameKey);
    List<Company> findByNameKeyContainingOrderByName(String q, Pageable page);
}
