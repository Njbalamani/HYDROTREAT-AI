package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.SensorReading;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface SensorReadingRepository extends JpaRepository<SensorReading, Long> {

    List<SensorReading> findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            Long sensorId, Instant from, Instant to);

    org.springframework.data.domain.Page<SensorReading> findBySensorIdAndRecordedAtBetweenOrderByRecordedAtDesc(
            Long sensorId, Instant from, Instant to, Pageable pageable);

    @Query("select r from SensorReading r where r.sensor.id = :sensorId order by r.recordedAt desc")
    List<SensorReading> findLatestForSensor(@Param("sensorId") Long sensorId, Pageable pageable);

    @Query("""
            select r from SensorReading r
            join fetch r.sensor s
            where s.plant.id = :plantId
              and r.recordedAt = (select max(r2.recordedAt) from SensorReading r2 where r2.sensor.id = s.id)
            """)
    List<SensorReading> findLatestPerSensorForPlant(@Param("plantId") Long plantId);

    @Query("""
            select r from SensorReading r
            where r.recordedAt >= :from and r.recordedAt < :to
            """)
    List<SensorReading> findInWindow(@Param("from") Instant from, @Param("to") Instant to);

    long countBySensorIdAndRecordedAtAfter(Long sensorId, Instant after);

    boolean existsBySensorIdAndRecordedAt(Long sensorId, Instant recordedAt);

    @Query("select count(r) from SensorReading r where r.sensor.id = :sensorId")
    long countForSensor(@Param("sensorId") Long sensorId);

    @Query("select max(r.recordedAt) from SensorReading r where r.sensor.id = :sensorId")
    Instant findLastTimestamp(@Param("sensorId") Long sensorId);

    long deleteByRecordedAtBefore(Instant cutoff);

    @Query("""
            select r.sensor.id, avg(r.value), min(r.value), max(r.value), count(r)
            from SensorReading r
            where r.sensor.id = :sensorId and r.recordedAt between :from and :to
            group by r.sensor.id
            """)
    Object[] findStats(@Param("sensorId") Long sensorId, @Param("from") Instant from, @Param("to") Instant to);
}
