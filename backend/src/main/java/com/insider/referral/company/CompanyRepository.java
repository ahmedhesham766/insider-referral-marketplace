package com.insider.referral.company;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByNameKey(String nameKey);

    /** Case-insensitive match; names that start with the text come first. */
    @Query("""
           select c from Company c where c.nameKey like concat('%', :key, '%')
           order by case when c.nameKey like concat(:key, '%') then 0 else 1 end, c.name
           """)
    List<Company> search(String key, Pageable page);

    List<Company> findByStatusOrderByName(Company.Status status, Pageable page);

    /** Admin list: pending first, then by name; optional filter by status and text. */
    @Query("""
           select c from Company c
           where (:status is null or c.status = :status)
             and (:key is null or c.nameKey like concat('%', cast(:key as string), '%'))
           order by case when c.status = com.insider.referral.company.Company.Status.PENDING then 0 else 1 end, c.name
           """)
    List<Company> adminList(Company.Status status, String key, Pageable page);
}
