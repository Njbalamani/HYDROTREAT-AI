package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.DomainEnums.PredictionType;
import com.hydrotreat.ai.domain.ProcessPrediction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProcessPredictionRepository extends JpaRepository<ProcessPrediction, Long> {
    List<ProcessPrediction> findTop50ByPlantIdOrderByCreatedAtDesc(Long plantId);

    List<ProcessPrediction> findTop50ByPlantIdAndPredictionTypeOrderByCreatedAtDesc(
            Long plantId, PredictionType predictionType);
}
