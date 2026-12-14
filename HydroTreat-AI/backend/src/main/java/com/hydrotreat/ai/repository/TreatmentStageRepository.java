package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.TreatmentStage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TreatmentStageRepository extends JpaRepository<TreatmentStage, Long> {
    List<TreatmentStage> findByPlantIdOrderBySequenceNoAsc(Long plantId);

    Optional<TreatmentStage> findByPlantIdAndCode(Long plantId, String code);
}
