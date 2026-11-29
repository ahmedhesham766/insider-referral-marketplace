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

    /**
     * Candidates to notify about a new opportunity (spec 4.4): role category and/or company match;
     * optional seniority and location narrow it (an interest without them matches anything).
     */
    @Query("""
           select distinct i.userId from CandidateInterest i
           where (i.roleCategory = :roleCategory or i.companyId = :companyId)
             and (i.seniority is null or :seniority is null or i.seniority = :seniority)
             and (i.location is null or i.location = '' or cast(:location as string) is null
                  or lower(cast(:location as string)) like lower(concat('%', i.location, '%')))
           """)
    List<Long> findMatchingCandidates(String roleCategory, Long companyId, String seniority, String location);
}
