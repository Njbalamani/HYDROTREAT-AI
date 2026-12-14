package com.hydrotreat.ai.repository;

import com.hydrotreat.ai.domain.SensorHourly;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SensorHourlyRepository extends JpaRepository<SensorHourly, Long> {
    List<SensorHourly> findBySensorIdAndBucketStartBetweenOrderByBucketStartAsc(
            Long sensorId, Instant from, Instant to);

    Optional<SensorHourly> findBySensorIdAndBucketStart(Long sensorId, Instant bucketStart);

    List<SensorHourly> findBySensorIdOrderByBucketStartDesc(Long sensorId, org.springframework.data.domain.Pageable pageable);

    long deleteByBucketStartBefore(Instant cutoff);
}
