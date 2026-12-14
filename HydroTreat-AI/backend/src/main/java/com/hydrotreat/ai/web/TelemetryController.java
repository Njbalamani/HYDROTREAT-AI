package com.hydrotreat.ai.web;

import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.mqtt.TelemetryMessage;
import com.hydrotreat.ai.repository.DeviceRepository;
import com.hydrotreat.ai.security.DevicePrincipal;
import com.hydrotreat.ai.service.IngestionService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/ingest")
public class TelemetryController {

    private final IngestionService ingestionService;
    private final DeviceRepository devices;

    public TelemetryController(IngestionService ingestionService, DeviceRepository devices) {
        this.ingestionService = ingestionService;
        this.devices = devices;
    }

    public record IngestRequest(@NotNull String sensorTag, Instant recordedAt, @NotNull Double value,
                                String qualityFlag, Boolean synthetic) {
    }

    @PostMapping("/readings")
    public ApiDtos.SensorReadingDto ingest(@AuthenticationPrincipal DevicePrincipal principal,
                                           @Valid @RequestBody IngestRequest request) {
        Device device = devices.findById(principal.deviceId())
                .orElseThrow(() -> new NoSuchElementException("Device not found"));
        var reading = ingestionService.ingest(device, request.sensorTag(), request.recordedAt(),
                request.value(), request.qualityFlag(), request.synthetic(), "API");
        return new ApiDtos.SensorReadingDto(reading.getId(), reading.getSensor().getId(),
                reading.getSensor().getTag(), reading.getSensor().getMeasurementType().name(),
                reading.getSensor().getUnit(), reading.getValue(), reading.getRecordedAt(),
                reading.getQualityFlag().name(), reading.isSynthetic(), reading.getSource());
    }

    @PostMapping("/batch")
    public List<ApiDtos.SensorReadingDto> ingestBatch(@AuthenticationPrincipal DevicePrincipal principal,
                                                      @RequestBody List<IngestRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            throw new IllegalArgumentException("Batch cannot be empty");
        }
        if (requests.size() > 100) {
            throw new IllegalArgumentException("Batch size cannot exceed 100 readings");
        }
        Device device = devices.findById(principal.deviceId())
                .orElseThrow(() -> new NoSuchElementException("Device not found"));
        return requests.stream().map(request -> {
            var reading = ingestionService.ingest(device, request.sensorTag(), request.recordedAt(),
                    request.value(), request.qualityFlag(), request.synthetic(), "API");
            return new ApiDtos.SensorReadingDto(reading.getId(), reading.getSensor().getId(),
                    reading.getSensor().getTag(), reading.getSensor().getMeasurementType().name(),
                    reading.getSensor().getUnit(), reading.getValue(), reading.getRecordedAt(),
                    reading.getQualityFlag().name(), reading.isSynthetic(), reading.getSource());
        }).toList();
    }
}
