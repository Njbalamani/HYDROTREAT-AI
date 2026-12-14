package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.ProcessUnit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProcessUnitRepository extends JpaRepository<ProcessUnit, Long> {
    List<ProcessUnit> findByStageIdOrderByCodeAsc(Long stageId);

    List<ProcessUnit> findByStagePlantIdOrderByCodeAsc(Long plantId);

    Optional<ProcessUnit> findByCode(String code);
}
