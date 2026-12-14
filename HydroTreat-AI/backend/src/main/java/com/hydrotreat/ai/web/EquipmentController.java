package com.hydrotreat.ai.web;

import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.service.MaintenanceService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class EquipmentController {

    private final MaintenanceService maintenanceService;
    private final AuditService auditService;

    public EquipmentController(MaintenanceService maintenanceService, AuditService auditService) {
        this.maintenanceService = maintenanceService;
        this.auditService = auditService;
    }

    @GetMapping("/plants/{plantId}/equipment")
    public List<ApiDtos.EquipmentDto> equipment(@PathVariable Long plantId) {
        return maintenanceService.equipmentForPlant(plantId);
    }

    @GetMapping("/plants/{plantId}/maintenance-orders")
    public List<ApiDtos.MaintenanceDto> orders(@PathVariable Long plantId) {
        return maintenanceService.ordersForPlant(plantId);
    }

    @PostMapping("/equipment/{equipmentId}/maintenance-orders")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.MaintenanceDto create(@PathVariable Long equipmentId,
                                         @RequestBody ApiDtos.MaintenanceRequest request,
                                         @AuthenticationPrincipal UserPrincipal principal,
                                         HttpServletRequest http) {
        ApiDtos.MaintenanceDto dto = maintenanceService.create(equipmentId, request, principal.getUsername());
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("equipmentId", equipmentId);
        detail.put("priority", dto.priority());
        detail.put("failureRiskAtCreation", dto.failureRiskAtCreation());
        auditService.record(principal.getUsername(), "USER", "MAINTENANCE_ORDER_CREATED",
                "MaintenanceOrder", String.valueOf(dto.id()), detail, http.getRemoteAddr());
        return dto;
    }

    @PatchMapping("/maintenance-orders/{id}/status")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.MaintenanceDto updateStatus(@PathVariable Long id,
                                               @RequestBody ApiDtos.MaintenanceStatusRequest request,
                                               @AuthenticationPrincipal UserPrincipal principal,
                                               HttpServletRequest http) {
        ApiDtos.MaintenanceDto dto = maintenanceService.updateStatus(id, request, principal.getUsername());
        auditService.record(principal.getUsername(), "USER", "MAINTENANCE_STATUS_CHANGED",
                "MaintenanceOrder", String.valueOf(id), Map.of("status", dto.status()), http.getRemoteAddr());
        return dto;
    }
}
