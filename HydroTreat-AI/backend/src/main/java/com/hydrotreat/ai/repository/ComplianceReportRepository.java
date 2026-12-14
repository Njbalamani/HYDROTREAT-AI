package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.ComplianceReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComplianceReportRepository extends JpaRepository<ComplianceReport, Long> {
    Optional<ComplianceReport> findByReportCode(String reportCode);

    List<ComplianceReport> findByPlantIdOrderByGeneratedAtDesc(Long plantId);
}
