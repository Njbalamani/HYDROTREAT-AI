package com.hydrotreat.ai.web;

import com.hydrotreat.ai.domain.DomainEnums.SludgeRecordType;
import com.hydrotreat.ai.domain.SludgeRecord;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.domain.TreatmentStage;
import com.hydrotreat.ai.repository.SludgeRecordRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.repository.TreatmentStageRepository;
import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.web.dto.ApiDtos;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
public class SludgeController {

    private final SludgeRecordRepository sludge;
    private final TreatmentPlantRepository plants;
    private final TreatmentStageRepository stages;
    private final AuditService auditService;

    public SludgeController(SludgeRecordRepository sludge, TreatmentPlantRepository plants,
                            TreatmentStageRepository stages, AuditService auditService) {
        this.sludge = sludge;
        this.plants = plants;
        this.stages = stages;
        this.auditService = auditService;
    }

    @GetMapping("/plants/{plantId}/sludge")
    public List<ApiDtos.SludgeDto> records(
            @PathVariable Long plantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(30, ChronoUnit.DAYS) : from;
        return sludge.findByPlantIdAndRecordedAtBetweenOrderByRecordedAtAsc(plantId, start, end).stream()
                .map(this::toDto).toList();
    }

    @GetMapping("/plants/{plantId}/sludge/summary")
    public Map<String, Object> summary(
            @PathVariable Long plantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(30, ChronoUnit.DAYS) : from;
        List<Object[]> aggregates = sludge.aggregateByType(plantId, start, end);
        Map<String, Object> byType = new LinkedHashMap<>();
        double totalKg = 0;
        for (Object[] row : aggregates) {
            Map<String, Object> item = new LinkedHashMap<>();
            double quantity = ((Number) row[1]).doubleValue();
            item.put("quantityKg", quantity);
            item.put("avgDrySolidsPct", row[2] == null ? null
                    : Math.round(((Number) row[2]).doubleValue() * 10.0) / 10.0);
            item.put("records", row[3]);
            byType.put(String.valueOf(row[0]), item);
            totalKg += quantity;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("plantId", plantId);
        out.put("periodStart", start);
        out.put("periodEnd", end);
        out.put("totalQuantityKg", totalKg);
        out.put("byType", byType);
        out.put("note", "Derived from stored sludge records. Synthetic seed records are for demonstration.");
        return out;
    }

    @PostMapping("/plants/{plantId}/sludge")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.SludgeDto create(@PathVariable Long plantId,
                                    @RequestBody ApiDtos.SludgeRequest request,
                                    @AuthenticationPrincipal UserPrincipal principal,
                                    HttpServletRequest http) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        if (request.quantityKg() == null || request.quantityKg() < 0) {
            throw new IllegalArgumentException("quantityKg must be zero or positive");
        }
        if (request.drySolidsPct() != null && (request.drySolidsPct() < 0 || request.drySolidsPct() > 100)) {
            throw new IllegalArgumentException("drySolidsPct must be between 0 and 100");
        }
        SludgeRecord record = new SludgeRecord();
        record.setPlant(plant);
        if (request.stageId() != null) {
            TreatmentStage stage = stages.findById(request.stageId())
                    .orElseThrow(() -> new NoSuchElementException("Stage not found: " + request.stageId()));
            record.setStage(stage);
        }
        try {
            record.setRecordType(SludgeRecordType.valueOf(
                    request.recordType() == null ? "PRODUCTION" : request.recordType().toUpperCase()));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown sludge record type: " + request.recordType());
        }
        record.setQuantityKg(request.quantityKg());
        record.setDrySolidsPct(request.drySolidsPct());
        record.setQualityParam(request.qualityParam());
        record.setDestination(request.destination());
        record.setContractor(request.contractor());
        record.setTransportRef(request.transportRef());
        record.setRecordedAt(request.recordedAt() == null ? Instant.now() : request.recordedAt());
        record.setNotes(request.notes());
        SludgeRecord saved = sludge.save(record);
        auditService.record(principal.getUsername(), "USER", "SLUDGE_RECORD_CREATED", "SludgeRecord",
                String.valueOf(saved.getId()), Map.of("plantId", plantId, "type", saved.getRecordType().name()),
                http.getRemoteAddr());
        return toDto(saved);
    }

    private ApiDtos.SludgeDto toDto(SludgeRecord s) {
        return new ApiDtos.SludgeDto(s.getId(), s.getStage() == null ? null : s.getStage().getId(),
                s.getRecordType().name(), s.getQuantityKg(), s.getDrySolidsPct(), s.getQualityParam(),
                s.getDestination(), s.getContractor(), s.getTransportRef(), s.getRecordedAt(), s.getNotes());
    }
}
