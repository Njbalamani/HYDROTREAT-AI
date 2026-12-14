package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.ComplianceRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ComplianceRuleRepository extends JpaRepository<ComplianceRule, Long> {
    @Query("""
            select r from ComplianceRule r
            where r.active = true and (r.plant.id = :plantId or r.plant is null)
            order by r.parameter asc
            """)
    List<ComplianceRule> findActiveForPlant(@Param("plantId") Long plantId);

    List<ComplianceRule> findAllByOrderByParameterAsc();
}
