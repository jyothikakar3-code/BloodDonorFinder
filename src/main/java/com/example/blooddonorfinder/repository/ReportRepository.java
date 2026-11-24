package com.example.blooddonorfinder.repository;

import com.example.blooddonorfinder.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {

    List<Report> findByResolvedFalseOrderByCreatedAtAsc();

    List<Report> findAllByOrderByCreatedAtDesc();
}
