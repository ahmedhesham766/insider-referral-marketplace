package com.insider.referral.opportunity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ReferrerOfferRepository extends JpaRepository<ReferrerOffer, Long> {
    List<ReferrerOffer> findByOpportunityIdAndStatusIn(Long opportunityId, Collection<ReferrerOffer.Status> statuses);
    List<ReferrerOffer> findByReferrerIdAndStatusNotOrderByCreatedAtDesc(Long referrerId, ReferrerOffer.Status status);
    boolean existsByOpportunityIdAndReferrerIdAndStatusNot(Long opportunityId, Long referrerId, ReferrerOffer.Status status);
    long countByOpportunityIdAndStatus(Long opportunityId, ReferrerOffer.Status status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from ReferrerOffer o where o.id = :id")
    Optional<ReferrerOffer> findForUpdate(Long id);
}
