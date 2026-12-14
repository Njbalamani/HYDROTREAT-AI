package com.hydrotreat.ai.web;

import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AiClient;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.service.PredictionService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PredictionController {

    private final PredictionService predictionService;
    private final AiClient aiClient;
    private final AuditService auditService;

    public PredictionController(PredictionService predictionService, AiClient aiClient, AuditService auditService) {
        this.predictionService = predictionService;
        this.aiClient = aiClient;
        this.auditService = auditService;
    }

    @PostMapping("/plants/{plantId}/predictions/{type}")
    @PreAuthorize("hasAnyRole('ENGINEER','ADMIN')")
    public List<ApiDtos.PredictionDto> predict(@PathVariable Long plantId, @PathVariable String type,
                                               @RequestBody(required = false) ApiDtos.PredictionRequest request,
                                               @AuthenticationPrincipal UserPrincipal principal,
                                               HttpServletRequest http) {
        List<ApiDtos.PredictionDto> result = predictionService.predict(plantId, type, request);
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("type", type);
        detail.put("predictions", result.size());
        auditService.record(principal.getUsername(), "USER", "PREDICTION_REQUESTED", "ProcessPrediction",
                String.valueOf(plantId), detail, http.getRemoteAddr());
        return result;
    }

    @GetMapping("/plants/{plantId}/predictions")
    public List<ApiDtos.PredictionDto> history(@PathVariable Long plantId,
                                               @RequestParam(required = false) String type) {
        return predictionService.history(plantId, type);
    }

    @PatchMapping("/predictions/{id}/review")
    @PreAuthorize("hasAnyRole('ENGINEER','ADMIN')")
    public ApiDtos.PredictionDto review(@PathVariable Long id,
                                        @RequestBody Map<String, Object> request,
                                        @AuthenticationPrincipal UserPrincipal principal,
                                        HttpServletRequest http) {
        Boolean approved = request.get("approved") == null
                ? Boolean.TRUE : Boolean.valueOf(String.valueOf(request.get("approved")));
        String note = request.get("note") == null ? null : String.valueOf(request.get("note"));
        ApiDtos.PredictionDto dto = predictionService.review(id, approved, note, principal.getUsername());
        auditService.record(principal.getUsername(), "USER", approved ? "PREDICTION_ACCEPTED" : "PREDICTION_FLAGGED",
                "ProcessPrediction", String.valueOf(id), Map.of("note", note == null ? "" : note),
                http.getRemoteAddr());
        return dto;
    }

    @GetMapping("/ai/models")
    public Map<String, Object> models() {
        return aiClient.models();
    }

    @GetMapping("/ai/health")
    public Map<String, Object> aiHealth() {
        Map<String, Object> health = new LinkedHashMap<>(aiClient.health());
        health.put("proxiedBy", "hydrotreat-backend");
        return health;
    }
}
