package com.hydrotreat.ai.scheduler;

import com.hydrotreat.ai.domain.Sensor;
import com.hydrotreat.ai.domain.SensorHourly;
import com.hydrotreat.ai.domain.SensorReading;
import com.hydrotreat.ai.repository.SensorHourlyRepository;
import com.hydrotreat.ai.repository.SensorReadingRepository;
import com.hydrotreat.ai.repository.SensorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class RollupService {

    private static final Logger log = LoggerFactory.getLogger(RollupService.class);

    private final SensorRepository sensors;
    private final SensorReadingRepository readings;
    private final SensorHourlyRepository hourly;

    public RollupService(SensorRepository sensors, SensorReadingRepository readings,
                         SensorHourlyRepository hourly) {
        this.sensors = sensors;
        this.readings = readings;
        this.hourly = hourly;
    }

    @Scheduled(fixedDelayString = "${hydrotreat.ingestion.rollup-interval-ms:600000}", initialDelay = 45000)
    @Transactional
    public void rollupRecentHours() {
        Instant currentHour = Instant.now().truncatedTo(ChronoUnit.HOURS);
        List<Sensor> all = sensors.findAll();
        int buckets = 0;
        for (Sensor sensor : all) {
            for (int i = 1; i <= 25; i++) {
                Instant start = currentHour.minus(i, ChronoUnit.HOURS);
                if (hourly.findBySensorIdAndBucketStart(sensor.getId(), start).isPresent()) {
                    continue;
                }
                List<SensorReading> window = readings.findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                        sensor.getId(), start, start.plus(1, ChronoUnit.HOURS));
                if (window.isEmpty()) {
                    continue;
                }
                double sum = 0, min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
                for (SensorReading r : window) {
                    sum += r.getValue();
                    min = Math.min(min, r.getValue());
                    max = Math.max(max, r.getValue());
                }
                double avg = sum / window.size();
                double variance = 0;
                for (SensorReading r : window) {
                    variance += Math.pow(r.getValue() - avg, 2);
                }
                double stddev = window.size() > 1 ? Math.sqrt(variance / (window.size() - 1)) : 0;
                hourly.save(new SensorHourly(sensor, start, avg, min, max, stddev, window.size()));
                buckets++;
            }
        }
        if (buckets > 0) {
            log.info("Created {} hourly time-series rollups", buckets);
        }
    }
}
