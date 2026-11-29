package com.insider.referral.request;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    Optional<Rating> findByRequestIdAndFromUser(Long requestId, Long fromUser);
}
