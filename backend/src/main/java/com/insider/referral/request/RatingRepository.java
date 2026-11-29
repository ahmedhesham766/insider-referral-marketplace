package com.insider.referral.request;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    Optional<Rating> findByRequestIdAndFromUser(Long requestId, Long fromUser);

    /** Latest written reviews about a user (only candidate -> referrer reviews are ever shown publicly). */
    List<Rating> findTop3ByToUserAndCommentIsNotNullOrderByCreatedAtDesc(Long toUser);
}
