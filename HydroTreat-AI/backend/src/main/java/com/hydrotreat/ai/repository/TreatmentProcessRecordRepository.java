package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.TreatmentProcessRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TreatmentProcessRecordRepository extends JpaRepository<TreatmentProcessRecord, Long> {
    List<TreatmentProcessRecord> findByPlantIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long plantId, Instant from, Instant to);

    List<TreatmentProcessRecord> findByStageIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long stageId, Instant from, Instant to);

    Optional<TreatmentProcessRecord> findFirstByPlantIdOrderByRecordedAtDesc(Long plantId);

    Optional<TreatmentProcessRecord> findFirstByStageIdOrderByRecordedAtDesc(Long stageId);
}
