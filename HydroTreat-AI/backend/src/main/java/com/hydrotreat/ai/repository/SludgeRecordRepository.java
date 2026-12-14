package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.SludgeRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface SludgeRecordRepository extends JpaRepository<SludgeRecord, Long> {
    List<SludgeRecord> findByPlantIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long plantId, Instant from, Instant to);

    List<SludgeRecord> findTop200ByPlantIdOrderByRecordedAtDesc(Long plantId);

    @Query("""
            select s.recordType, sum(s.quantityKg), avg(s.drySolidsPct), count(s)
            from SludgeRecord s
            where s.plant.id = :plantId and s.recordedAt between :from and :to
            group by s.recordType
            """)
    List<Object[]> aggregateByType(@Param("plantId") Long plantId,
                                   @Param("from") Instant from,
                                   @Param("to") Instant to);
}
