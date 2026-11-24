package com.example.blooddonorfinder.repository;

import com.example.blooddonorfinder.entity.ReportModerationAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportModerationActionRepository extends JpaRepository<ReportModerationAction, Long> {

    List<ReportModerationAction> findByReportIdOrderByCreatedAtAsc(Long reportId);
}
