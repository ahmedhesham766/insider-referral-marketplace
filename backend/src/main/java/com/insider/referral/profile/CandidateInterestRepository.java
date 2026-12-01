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
     * Alerts that may match a new opportunity (spec 4.4): every part the alert sets must match (Civil Engineering +
     * Construction means civil engineering jobs in construction); unset fields match anything. Keywords are checked by the caller
     * (whole words in the title and description). Only active, approved job seekers.
     */
    @Query("""
           select i from CandidateInterest i
           where (i.fieldId is null or i.fieldId = :fieldId)
             and (i.specializationId is null or i.specializationId = :specializationId)
             and (i.industryId is null or i.industryId = :industryId)
             and (i.companyId is null or i.companyId = :companyId)
             and (i.fieldId is not null or i.industryId is not null or i.companyId is not null or i.keyword is not null)
             and (i.seniority is null or :seniority is null or i.seniority = :seniority)
             and (i.location is null or i.location = '' or cast(:location as string) is null
                  or lower(cast(:location as string)) like lower(concat('%', i.location, '%')))
             and exists (select 1 from User u where u.id = i.userId
                         and u.status = com.insider.referral.user.User.Status.ACTIVE
                         and u.approvalStatus = com.insider.referral.user.User.Approval.APPROVED)
           """)
    List<CandidateInterest> findMatching(Long fieldId, Long specializationId, Long industryId, Long companyId,
                                         String seniority, String location);
}
