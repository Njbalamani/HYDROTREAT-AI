package com.hydrotreat.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydrotreat.ai.domain.AuditLog;
import com.hydrotreat.ai.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AuditService {

    private final AuditLogRepository auditLogs;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogs, ObjectMapper objectMapper) {
        this.auditLogs = auditLogs;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(String actor, String actorType, String action, String entityType,
                       String entityId, Map<String, Object> detail, String ipAddress) {
        String json = null;
        if (detail != null) {
            try {
                json = objectMapper.writeValueAsString(detail);
            } catch (JsonProcessingException e) {
                json = "{\"serialization_error\":true}";
            }
        }
        auditLogs.save(new AuditLog(actor, actorType, action, entityType, entityId, json, ipAddress));
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> page(int page, int size, String actor) {
        PageRequest request = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200));
        if (actor == null || actor.isBlank()) {
            return auditLogs.findAllByOrderByCreatedAtDesc(request);
        }
        return auditLogs.findByActorContainingIgnoreCaseOrderByCreatedAtDesc(actor, request);
    }
}
