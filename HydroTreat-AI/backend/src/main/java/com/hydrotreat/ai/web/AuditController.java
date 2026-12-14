package com.hydrotreat.ai.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydrotreat.ai.domain.AuditLog;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public AuditController(AuditService auditService, ObjectMapper objectMapper) {
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<ApiDtos.AuditDto> page(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "50") int size,
                                       @RequestParam(required = false) String actor) {
        return auditService.page(page, size, actor).map(this::toDto);
    }

    private ApiDtos.AuditDto toDto(AuditLog log) {
        Object detail = null;
        if (log.getDetailJson() != null) {
            try {
                detail = objectMapper.readValue(log.getDetailJson(), Object.class);
            } catch (Exception e) {
                detail = Map.of("raw", log.getDetailJson());
            }
        }
        return new ApiDtos.AuditDto(log.getId(), log.getActor(), log.getActorType(), log.getAction(),
                log.getEntityType(), log.getEntityId(), detail, log.getIpAddress(), log.getCreatedAt());
    }
}
