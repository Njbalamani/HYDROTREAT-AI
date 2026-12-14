package com.hydrotreat.ai.web;

import com.hydrotreat.ai.service.SensorService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import com.hydrotreat.ai.web.dto.TwinDtos;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/api")
public class SensorController {

    private final SensorService sensorService;

    public SensorController(SensorService sensorService) {
        this.sensorService = sensorService;
    }

    @GetMapping("/plants/{plantId}/sensors")
    public List<TwinDtos.SensorCard> sensors(@PathVariable Long plantId) {
        return sensorService.cardsForPlant(plantId);
    }

    @GetMapping("/sensors/{id}")
    public TwinDtos.SensorCard sensor(@PathVariable Long id) {
        return sensorService.card(id);
    }

    @GetMapping("/sensors/{id}/readings")
    public List<ApiDtos.SensorReadingDto> readings(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "1440") int limit) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(24, ChronoUnit.HOURS) : from;
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("from must be before to");
        }
        return sensorService.readingsList(id, start, end, Math.min(limit, 5000));
    }

    @GetMapping("/sensors/{id}/readings/paged")
    public org.springframework.data.domain.Page<ApiDtos.SensorReadingDto> readingsPaged(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(24, ChronoUnit.HOURS) : from;
        return sensorService.readings(id, start, end, page, size);
    }

    @GetMapping("/sensors/{id}/hourly")
    public List<ApiDtos.SensorReadingDto> hourly(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(7, ChronoUnit.DAYS) : from;
        return sensorService.hourly(id, start, end);
    }

    @GetMapping("/sensors/{id}/stats")
    public ApiDtos.SensorStatsDto stats(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(24, ChronoUnit.HOURS) : from;
        return sensorService.stats(id, start, end);
    }
}
