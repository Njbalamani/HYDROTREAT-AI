package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.Alert;
import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.domain.DomainEnums.QualityFlag;
import com.hydrotreat.ai.domain.DomainEnums.Severity;
import com.hydrotreat.ai.domain.Sensor;
import com.hydrotreat.ai.domain.SensorReading;
import com.hydrotreat.ai.repository.AlertRepository;
import com.hydrotreat.ai.repository.SensorReadingRepository;
import com.hydrotreat.ai.repository.SensorRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import com.hydrotreat.ai.websocket.TelemetryWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final SensorRepository sensors;
    private final SensorReadingRepository readings;
    private final AlertRepository alerts;
    private final DeviceService deviceService;
    private final TelemetryWebSocketHandler broadcaster;
    private final int maxReadingsPerMinute;

    public IngestionService(SensorRepository sensors, SensorReadingRepository readings,
                            AlertRepository alerts, DeviceService deviceService,
                            TelemetryWebSocketHandler broadcaster,
                            @Value("${hydrotreat.ingestion.max-readings-per-device-per-minute}") int maxReadingsPerMinute) {
        this.sensors = sensors;
        this.readings = readings;
        this.alerts = alerts;
        this.deviceService = deviceService;
        this.broadcaster = broadcaster;
        this.maxReadingsPerMinute = maxReadingsPerMinute;
    }

    @Transactional
    public SensorReading ingest(Device device, String sensorTag, Instant recordedAt, Double value,
                                String qualityFlag, Boolean synthetic, String source) {
        if (sensorTag == null || sensorTag.isBlank()) {
            throw new IllegalArgumentException("sensorTag is required");
        }
        if (value == null || !Double.isFinite(value)) {
            throw new IllegalArgumentException("value must be a finite number");
        }
        Instant ts = recordedAt == null ? Instant.now() : recordedAt;
        Instant now = Instant.now();
        if (ts.isAfter(now.plus(Duration.ofMinutes(5)))) {
            throw new IllegalArgumentException("recordedAt cannot be more than 5 minutes in the future");
        }
        if (ts.isBefore(now.minus(Duration.ofDays(180)))) {
            throw new IllegalArgumentException("recordedAt is too far in the past for live ingestion");
        }

        Sensor sensor = sensors.findByTag(sensorTag)
                .orElseThrow(() -> new IllegalArgumentException("Unknown sensor tag: " + sensorTag));
        if (sensor.getDevice() == null || !sensor.getDevice().getId().equals(device.getId())) {
            throw new IllegalArgumentException("Sensor " + sensorTag + " is not registered to this device");
        }
        if (readings.existsBySensorIdAndRecordedAt(sensor.getId(), ts)) {
            throw new IllegalArgumentException("Duplicate reading for sensor " + sensorTag + " at " + ts);
        }
        long recent = readings.countBySensorIdAndRecordedAtAfter(sensor.getId(), now.minus(Duration.ofMinutes(1)));
        if (recent > maxReadingsPerMinute) {
            throw new IllegalStateException("Sensor rate limit exceeded (max " + maxReadingsPerMinute + "/minute)");
        }

        boolean outsideRange = (sensor.getMinValid() != null && value < sensor.getMinValid())
                || (sensor.getMaxValid() != null && value > sensor.getMaxValid());
        QualityFlag flag = parseFlag(qualityFlag);
        if (outsideRange) {
            flag = QualityFlag.SUSPECT;
        }

        boolean isSynthetic = Boolean.TRUE.equals(synthetic) || "SIMULATOR".equalsIgnoreCase(source)
                || "SEED".equalsIgnoreCase(source);
        boolean previousSuspect = previousWasSuspect(sensor.getId());
        SensorReading reading = new SensorReading(sensor, ts, value, flag, source == null ? "API" : source, isSynthetic);
        SensorReading saved = readings.save(reading);
        deviceService.touch(device, now);

        if (outsideRange && !previousSuspect) {
            alert(sensor, "SENSOR_RANGE_EXCEEDED", Severity.MEDIUM,
                    "Reading %.2f %s from %s is outside configured valid range [%s, %s]".formatted(
                            value, sensor.getUnit(), sensor.getTag(),
                            sensor.getMinValid(), sensor.getMaxValid()));
        }

        broadcaster.broadcast(Map.of(
                "type", "telemetry",
                "reading", new ApiDtos.SensorReadingDto(saved.getId(), sensor.getId(), sensor.getTag(),
                        sensor.getMeasurementType().name(), sensor.getUnit(), saved.getValue(),
                        saved.getRecordedAt(), saved.getQualityFlag().name(), saved.isSynthetic(), saved.getSource())));
        return saved;
    }

    private boolean previousWasSuspect(Long sensorId) {
        List<SensorReading> latest = readings.findLatestForSensor(sensorId, PageRequest.of(0, 1));
        return !latest.isEmpty() && latest.get(0).getQualityFlag() != QualityFlag.GOOD
                && latest.get(0).getQualityFlag() != QualityFlag.MISSING;
    }

    private void alert(Sensor sensor, String type, Severity severity, String message) {
        Alert alert = new Alert(sensor.getPlant(), type, severity, message, "SENSOR", sensor.getTag());
        alerts.save(alert);
        broadcaster.broadcast(Map.of("type", "alert", "alertType", type, "severity", severity.name(),
                "message", message, "sensorTag", sensor.getTag(), "createdAt", alert.getCreatedAt()));
        log.info("Raised {} alert for sensor {}: {}", type, sensor.getTag(), message);
    }

    private QualityFlag parseFlag(String raw) {
        if (raw == null || raw.isBlank()) {
            return QualityFlag.GOOD;
        }
        try {
            return QualityFlag.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return QualityFlag.GOOD;
        }
    }
}
