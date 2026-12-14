package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.WaterSample;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface WaterSampleRepository extends JpaRepository<WaterSample, Long> {
    Optional<WaterSample> findBySampleCode(String sampleCode);

    List<WaterSample> findByPlantIdOrderBySampledAtDesc(Long plantId);

    List<WaterSample> findByPlantIdAndSampledAtBetweenOrderBySampledAtAsc(Long plantId, Instant from, Instant to);
}
