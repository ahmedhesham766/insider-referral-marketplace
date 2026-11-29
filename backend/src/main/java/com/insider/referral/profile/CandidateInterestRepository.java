package com.insider.referral.profile;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface CandidateInterestRepository extends JpaRepository<CandidateInterest, Long> {
    List<CandidateInterest> findByUserId(Long userId);

    @Modifying
    @Query("delete from CandidateInterest i where i.userId = :userId")
    void deleteByUserId(Long userId);

    /** Candidates to notify about a new opportunity (spec 4.4): role category and/or company match. */
    @Query("""
           select distinct i.userId from CandidateInterest i
           where (i.roleCategory = :roleCategory or i.companyId = :companyId)
             and (i.seniority is null or :seniority is null or i.seniority = :seniority)
           """)
    List<Long> findMatchingCandidates(String roleCategory, Long companyId, String seniority);
}
