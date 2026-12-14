package com.hydrotreat.ai.web;

import com.hydrotreat.ai.domain.DomainEnums.IncidentStatus;
import com.hydrotreat.ai.domain.DomainEnums.Severity;
import com.hydrotreat.ai.domain.EnvironmentalIncident;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.repository.EnvironmentalIncidentRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AuditService;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class IncidentController {

    private final EnvironmentalIncidentRepository incidents;
    private final TreatmentPlantRepository plants;
    private final AuditService auditService;

    public IncidentController(EnvironmentalIncidentRepository incidents, TreatmentPlantRepository plants,
                              AuditService auditService) {
        this.incidents = incidents;
        this.plants = plants;
        this.auditService = auditService;
    }

    @GetMapping("/plants/{plantId}/incidents")
    public List<ApiDtos.IncidentDto> list(@PathVariable Long plantId) {
        return incidents.findByPlantIdOrderByOccurredAtDesc(plantId).stream().map(this::toDto).toList();
    }

    @PostMapping("/plants/{plantId}/incidents")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.IncidentDto create(@PathVariable Long plantId,
                                      @RequestBody ApiDtos.IncidentRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      HttpServletRequest http) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        if (request.description() == null || request.description().isBlank()) {
            throw new IllegalArgumentException("description is required");
        }
        EnvironmentalIncident incident = new EnvironmentalIncident();
        incident.setPlant(plant);
        incident.setCode("INC-" + Instant.now().toEpochMilli() + "-"
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        incident.setIncidentType(request.incidentType() == null ? "UNCLASSIFIED" : request.incidentType());
        incident.setSeverity(parseSeverity(request.severity()));
        incident.setOccurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt());
        incident.setReportedAt(Instant.now());
        incident.setDescription(request.description());
        incident.setStatus(IncidentStatus.OPEN);
        incident.setCorrectiveAction(request.correctiveAction());
        incident.setReportedBy(principal.getUsername());
        EnvironmentalIncident saved = incidents.save(incident);
        auditService.record(principal.getUsername(), "USER", "ENVIRONMENTAL_INCIDENT_CREATED",
                "EnvironmentalIncident", String.valueOf(saved.getId()),
                Map.of("severity", saved.getSeverity().name(), "type", saved.getIncidentType()), http.getRemoteAddr());
        return toDto(saved);
    }

    @PatchMapping("/incidents/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.IncidentDto update(@PathVariable Long id,
                                      @RequestBody ApiDtos.IncidentUpdateRequest request,
                                      @AuthenticationPrincipal UserPrincipal principal,
                                      HttpServletRequest http) {
        EnvironmentalIncident incident = incidents.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Incident not found: " + id));
        if (request.status() != null) {
            try {
                IncidentStatus status = IncidentStatus.valueOf(request.status().toUpperCase());
                incident.setStatus(status);
                if (status == IncidentStatus.CLOSED || status == IncidentStatus.RESOLVED) {
                    incident.setClosedAt(Instant.now());
                }
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Unknown incident status: " + request.status());
            }
        }
        if (request.correctiveAction() != null) {
            incident.setCorrectiveAction(request.correctiveAction());
        }
        if (request.notes() != null) {
            incident.setDescription(incident.getDescription() + "\n[Update by " + principal.getUsername()
                    + "]: " + request.notes());
        }
        EnvironmentalIncident saved = incidents.save(incident);
        auditService.record(principal.getUsername(), "USER", "ENVIRONMENTAL_INCIDENT_UPDATED",
                "EnvironmentalIncident", String.valueOf(id), Map.of("status", saved.getStatus().name()),
                http.getRemoteAddr());
        return toDto(saved);
    }

    private Severity parseSeverity(String raw) {
        try {
            return raw == null ? Severity.MEDIUM : Severity.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown severity: " + raw);
        }
    }

    private ApiDtos.IncidentDto toDto(EnvironmentalIncident i) {
        return new ApiDtos.IncidentDto(i.getId(), i.getCode(), i.getIncidentType(), i.getSeverity().name(),
                i.getOccurredAt(), i.getReportedAt(), i.getDescription(), i.getStatus().name(),
                i.getCorrectiveAction(), i.getReportedBy(), i.getClosedAt());
    }
}
