package com.insider.referral.user;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface BlacklistRepository extends JpaRepository<BlacklistEntry, Long> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByLinkedinUrl(String linkedinUrl);
    List<BlacklistEntry> findAllByOrderByCreatedAtDesc();

    @Modifying
    @Query("delete from BlacklistEntry b where b.userId = :userId")
    int deleteByUserId(Long userId);
}
