package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.Sensor;
import com.hydrotreat.ai.domain.SensorHourly;
import com.hydrotreat.ai.domain.SensorReading;
import com.hydrotreat.ai.repository.SensorHourlyRepository;
import com.hydrotreat.ai.repository.SensorReadingRepository;
import com.hydrotreat.ai.repository.SensorRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import com.hydrotreat.ai.web.dto.TwinDtos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class SensorService {

    private final SensorRepository sensors;
    private final SensorReadingRepository readings;
    private final SensorHourlyRepository hourly;

    public SensorService(SensorRepository sensors, SensorReadingRepository readings, SensorHourlyRepository hourly) {
        this.sensors = sensors;
        this.readings = readings;
        this.hourly = hourly;
    }

    @Transactional(readOnly = true)
    public Sensor require(Long id) {
        return sensors.findById(id).orElseThrow(() -> new NoSuchElementException("Sensor not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<TwinDtos.SensorCard> cardsForPlant(Long plantId) {
        Map<Long, SensorReading> latest = new HashMap<>();
        for (SensorReading reading : readings.findLatestPerSensorForPlant(plantId)) {
            latest.put(reading.getSensor().getId(), reading);
        }
        return sensors.findByPlantIdOrderByTagAsc(plantId).stream()
                .map(sensor -> toCard(sensor, latest.get(sensor.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public TwinDtos.SensorCard card(Long sensorId) {
        Sensor sensor = require(sensorId);
        List<SensorReading> latest = readings.findLatestForSensor(sensorId, PageRequest.of(0, 1));
        return toCard(sensor, latest.isEmpty() ? null : latest.get(0));
    }

    private TwinDtos.SensorCard toCard(Sensor sensor, SensorReading reading) {
        return new TwinDtos.SensorCard(sensor.getId(), sensor.getTag(), sensor.getName(),
                sensor.getMeasurementType().name(), sensor.getUnit(), sensor.getMinValid(), sensor.getMaxValid(),
                sensor.getStatus(), sensor.getCalibrationDueAt(),
                reading == null ? null : reading.getValue(),
                reading == null ? null : reading.getRecordedAt(),
                reading == null ? null : reading.getQualityFlag().name(),
                reading == null ? null : reading.isSynthetic());
    }

    @Transactional(readOnly = true)
    public Page<ApiDtos.SensorReadingDto> readings(Long sensorId, Instant from, Instant to, int page, int size) {
        Sensor sensor = require(sensorId);
        Page<SensorReading> result = readings.findBySensorIdAndRecordedAtBetweenOrderByRecordedAtDesc(
                sensorId, from, to, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 2000)));
        return result.map(r -> new ApiDtos.SensorReadingDto(r.getId(), sensor.getId(), sensor.getTag(),
                sensor.getMeasurementType().name(), sensor.getUnit(), r.getValue(), r.getRecordedAt(),
                r.getQualityFlag().name(), r.isSynthetic(), r.getSource()));
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.SensorReadingDto> readingsList(Long sensorId, Instant from, Instant to, int limit) {
        Sensor sensor = require(sensorId);
        List<SensorReading> list = readings.findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                sensorId, from, to);
        int start = Math.max(0, list.size() - Math.min(Math.max(limit, 1), 5000));
        List<ApiDtos.SensorReadingDto> out = new ArrayList<>();
        for (SensorReading r : list.subList(start, list.size())) {
            out.add(new ApiDtos.SensorReadingDto(r.getId(), sensor.getId(), sensor.getTag(),
                    sensor.getMeasurementType().name(), sensor.getUnit(), r.getValue(), r.getRecordedAt(),
                    r.getQualityFlag().name(), r.isSynthetic(), r.getSource()));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.SensorReadingDto> hourly(Long sensorId, Instant from, Instant to) {
        Sensor sensor = require(sensorId);
        List<SensorHourly> list = hourly.findBySensorIdAndBucketStartBetweenOrderByBucketStartAsc(sensorId, from, to);
        List<ApiDtos.SensorReadingDto> out = new ArrayList<>();
        for (SensorHourly h : list) {
            out.add(new ApiDtos.SensorReadingDto(h.getId(), sensorId, sensor.getTag(),
                    sensor.getMeasurementType().name(), sensor.getUnit(), h.getAvgValue(), h.getBucketStart(),
                    "GOOD", true, "ROLLUP"));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public ApiDtos.SensorStatsDto stats(Long sensorId, Instant from, Instant to) {
        Sensor sensor = require(sensorId);
        List<SensorReading> window = readings.findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(sensorId, from, to);
        if (window.isEmpty()) {
            return new ApiDtos.SensorStatsDto(sensorId, sensor.getTag(), sensor.getUnit(), from, to,
                    0, null, null, null, null, null);
        }
        double sum = 0, min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (SensorReading r : window) {
            sum += r.getValue();
            min = Math.min(min, r.getValue());
            max = Math.max(max, r.getValue());
        }
        SensorReading last = window.get(window.size() - 1);
        return new ApiDtos.SensorStatsDto(sensorId, sensor.getTag(), sensor.getUnit(), from, to,
                window.size(), WaterQualityCalculator.round(sum / window.size(), 3),
                WaterQualityCalculator.round(min, 3), WaterQualityCalculator.round(max, 3),
                last.getValue(), last.getRecordedAt());
    }

    public static Instant defaultFrom() {
        return Instant.now().minus(24, ChronoUnit.HOURS);
    }

    public static Instant defaultTo() {
        return Instant.now().plusSeconds(60);
    }

    public List<Sensor> allForPlant(Long plantId) {
        return sensors.findByPlantIdOrderByTagAsc(plantId);
    }
}
