package com.insider.referral.request;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProofRepository extends JpaRepository<Proof, Long> {
    List<Proof> findByRequestIdOrderByCreatedAtAsc(Long requestId);
}
