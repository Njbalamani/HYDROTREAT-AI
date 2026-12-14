package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.Alert;
import com.hydrotreat.ai.repository.AlertRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class AlertService {

    private final AlertRepository alerts;

    public AlertService(AlertRepository alerts) {
        this.alerts = alerts;
    }

    @Transactional(readOnly = true)
    public List<ApiDtos.AlertDto> list(Long plantId, boolean onlyOpen) {
        List<Alert> list;
        if (plantId != null) {
            list = alerts.findByPlantIdOrderByCreatedAtDesc(plantId);
        } else if (onlyOpen) {
            list = alerts.findTop100ByAcknowledgedFalseOrderByCreatedAtDesc();
        } else {
            list = alerts.findTop100ByOrderByCreatedAtDesc();
        }
        if (onlyOpen) {
            list = list.stream().filter(a -> !a.isAcknowledged()).toList();
        }
        return list.stream().map(this::toDto).toList();
    }

    @Transactional
    public ApiDtos.AlertDto acknowledge(Long id, String actor) {
        Alert alert = alerts.findById(id).orElseThrow(() -> new NoSuchElementException("Alert not found: " + id));
        alert.setAcknowledged(true);
        alert.setAcknowledgedBy(actor);
        alert.setAcknowledgedAt(Instant.now());
        return toDto(alerts.save(alert));
    }

    public ApiDtos.AlertDto toDto(Alert a) {
        return new ApiDtos.AlertDto(a.getId(),
                a.getPlant() == null ? null : a.getPlant().getId(),
                a.getAlertType(), a.getSeverity().name(), a.getMessage(), a.getSourceType(), a.getSourceId(),
                a.isAcknowledged(), a.getAcknowledgedBy(), a.getAcknowledgedAt(), a.getCreatedAt());
    }
}
