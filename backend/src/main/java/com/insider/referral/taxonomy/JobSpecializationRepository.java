package com.insider.referral.taxonomy;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JobSpecializationRepository extends JpaRepository<JobSpecialization, Long> {
    boolean existsByCode(String code);
    boolean existsByFieldIdAndNameIgnoreCase(Long fieldId, String name);
}
