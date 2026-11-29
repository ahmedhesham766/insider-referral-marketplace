package com.insider.referral.report;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByStatusOrderByCreatedAtAsc(Report.Status status, Pageable page);
    boolean existsByRequestIdAndStatus(Long requestId, Report.Status status);
    boolean existsByRequestIdAndReporterIdAndStatus(Long requestId, Long reporterId, Report.Status status);
    long countByStatus(Report.Status status);
}
