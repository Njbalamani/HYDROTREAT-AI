package com.hydrotreat.ai.web;

import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AlertService;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;
    private final AuditService auditService;

    public AlertController(AlertService alertService, AuditService auditService) {
        this.alertService = alertService;
        this.auditService = auditService;
    }

    @GetMapping
    public List<ApiDtos.AlertDto> list(@RequestParam(required = false) Long plantId,
                                       @RequestParam(defaultValue = "false") boolean open) {
        return alertService.list(plantId, open);
    }

    @PatchMapping("/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.AlertDto acknowledge(@PathVariable Long id,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest http) {
        ApiDtos.AlertDto dto = alertService.acknowledge(id, principal.getUsername());
        auditService.record(principal.getUsername(), "USER", "ALERT_ACKNOWLEDGED", "Alert", String.valueOf(id),
                Map.of("alertType", dto.alertType()), http.getRemoteAddr());
        return dto;
    }
}
