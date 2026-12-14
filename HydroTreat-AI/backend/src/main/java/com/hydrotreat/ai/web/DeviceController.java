package com.hydrotreat.ai.web;

import com.hydrotreat.ai.domain.DeviceEvent;
import com.hydrotreat.ai.repository.DeviceEventRepository;
import com.hydrotreat.ai.repository.DeviceRepository;
import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.service.DeviceService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import com.hydrotreat.ai.web.dto.DeviceDto;
import com.hydrotreat.ai.web.dto.DeviceRegistrationResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DeviceController {

    private final DeviceService deviceService;
    private final DeviceEventRepository events;
    private final DeviceRepository devices;
    private final AuditService auditService;

    public DeviceController(DeviceService deviceService, DeviceEventRepository events,
                            DeviceRepository devices, AuditService auditService) {
        this.deviceService = deviceService;
        this.events = events;
        this.devices = devices;
        this.auditService = auditService;
    }

    @GetMapping("/plants/{plantId}/devices")
    public List<DeviceDto> devices(@PathVariable Long plantId) {
        return deviceService.listForPlant(plantId);
    }

    @PostMapping("/plants/{plantId}/devices")
    @PreAuthorize("hasRole('ADMIN')")
    public DeviceRegistrationResponse register(@PathVariable Long plantId,
                                               @RequestBody ApiDtos.DeviceRequest request,
                                               @AuthenticationPrincipal UserPrincipal principal,
                                               HttpServletRequest http) {
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Device name is required");
        }
        DeviceRegistrationResponse response = deviceService.register(plantId, request.name(), request.firmware());
        auditService.record(principal.getUsername(), "USER", "DEVICE_REGISTERED", "Device",
                String.valueOf(response.id()), Map.of("deviceKey", response.deviceKey()), http.getRemoteAddr());
        return response;
    }

    @GetMapping("/plants/{plantId}/device-events")
    @Transactional(readOnly = true)
    public List<ApiDtos.DeviceEventDto> events(@PathVariable Long plantId) {
        return events.findTop100ByDevicePlantIdOrderByOccurredAtDesc(plantId).stream()
                .map(e -> new ApiDtos.DeviceEventDto(e.getId(), e.getDevice().getId(), e.getDevice().getName(),
                        e.getEventType(), e.getSeverity().name(), e.getMessage(), e.getOccurredAt(),
                        e.isAcknowledged(), e.getAcknowledgedAt()))
                .toList();
    }

    @GetMapping("/devices/events")
    @PreAuthorize("hasAnyRole('ENGINEER','ADMIN')")
    @Transactional(readOnly = true)
    public List<ApiDtos.DeviceEventDto> allEvents() {
        return events.findTop100ByOrderByOccurredAtDesc().stream()
                .map(e -> new ApiDtos.DeviceEventDto(e.getId(), e.getDevice().getId(), e.getDevice().getName(),
                        e.getEventType(), e.getSeverity().name(), e.getMessage(), e.getOccurredAt(),
                        e.isAcknowledged(), e.getAcknowledgedAt()))
                .toList();
    }
}
