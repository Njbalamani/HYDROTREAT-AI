package com.hydrotreat.ai.scheduler;

import com.hydrotreat.ai.repository.SensorHourlyRepository;
import com.hydrotreat.ai.repository.SensorReadingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Component
public class RetentionService {

    private static final Logger log = LoggerFactory.getLogger(RetentionService.class);

    private final SensorReadingRepository readings;
    private final SensorHourlyRepository hourly;
    private final int retentionDays;

    public RetentionService(SensorReadingRepository readings, SensorHourlyRepository hourly,
                            @Value("${hydrotreat.ingestion.retention-days}") int retentionDays) {
        this.readings = readings;
        this.hourly = hourly;
        this.retentionDays = retentionDays;
    }

    @Scheduled(cron = "${hydrotreat.ingestion.retention-cron:0 15 3 * * *}")
    @Transactional
    public void purgeOldReadings() {
        Instant readingCutoff = Instant.now().minus(Duration.ofDays(retentionDays));
        long removedReadings = readings.deleteByRecordedAtBefore(readingCutoff);
        long removedHourly = hourly.deleteByBucketStartBefore(Instant.now().minus(Duration.ofDays(365)));
        if (removedReadings > 0 || removedHourly > 0) {
            log.info("Time-series retention removed {} raw readings and {} hourly rollups",
                    removedReadings, removedHourly);
        }
    }
}
