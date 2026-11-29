package com.insider.referral.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PhoneOtpRepository extends JpaRepository<PhoneOtp, Long> {
    Optional<PhoneOtp> findFirstByUserIdAndConsumedFalseOrderByCreatedAtDesc(Long userId);
}
