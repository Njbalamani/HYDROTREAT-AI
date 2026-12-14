package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.WaterQualityResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface WaterQualityResultRepository extends JpaRepository<WaterQualityResult, Long> {
    List<WaterQualityResult> findBySampleIdOrderByParameterAsc(Long sampleId);

    List<WaterQualityResult> findBySamplePlantIdAndAnalyzedAtBetweenOrderByAnalyzedAtAsc(
            Long plantId, Instant from, Instant to);

    List<WaterQualityResult> findBySamplePlantIdOrderByAnalyzedAtDesc(Long plantId);

    @Query("""
            select w.parameter, count(w), avg(w.value), max(w.value)
            from WaterQualityResult w
            where w.sample.plant.id = :plantId and w.analyzedAt between :from and :to
            group by w.parameter
            """)
    List<Object[]> aggregateForPlant(@Param("plantId") Long plantId,
                                     @Param("from") Instant from,
                                     @Param("to") Instant to);
}
