package com.hydrotreat.ai.web;

import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.domain.TreatmentProcessRecord;
import com.hydrotreat.ai.domain.TreatmentStage;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.repository.TreatmentProcessRecordRepository;
import com.hydrotreat.ai.repository.TreatmentStageRepository;
import com.hydrotreat.ai.security.UserPrincipal;
import com.hydrotreat.ai.service.AuditService;
import com.hydrotreat.ai.service.ProcessService;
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
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api")
public class ProcessController {

    private final ProcessService processService;
    private final TreatmentPlantRepository plants;
    private final TreatmentStageRepository stages;
    private final TreatmentProcessRecordRepository records;
    private final AuditService auditService;

    public ProcessController(ProcessService processService, TreatmentPlantRepository plants,
                             TreatmentStageRepository stages, TreatmentProcessRecordRepository records,
                             AuditService auditService) {
        this.processService = processService;
        this.plants = plants;
        this.stages = stages;
        this.records = records;
        this.auditService = auditService;
    }

    @GetMapping("/plants/{plantId}/process/records")
    public List<ApiDtos.ProcessRecordDto> records(
            @PathVariable Long plantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) Long stageId) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(7, ChronoUnit.DAYS) : from;
        return processService.records(plantId, start, end, stageId);
    }

    @GetMapping("/plants/{plantId}/process/latest")
    public ApiDtos.ProcessRecordDto latest(@PathVariable Long plantId) {
        return processService.latest(plantId);
    }

    @GetMapping("/plants/{plantId}/process/efficiency")
    public List<ApiDtos.EfficiencyDto> efficiency(
            @PathVariable Long plantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(24, ChronoUnit.HOURS) : from;
        return processService.efficiencyForPlant(plantId, start, end);
    }

    @PostMapping("/plants/{plantId}/process/records")
    @PreAuthorize("hasAnyRole('OPERATOR','ENGINEER','ADMIN')")
    public ApiDtos.ProcessRecordDto create(@PathVariable Long plantId,
                                           @RequestBody ApiDtos.ProcessRecordRequest request,
                                           @AuthenticationPrincipal UserPrincipal principal,
                                           HttpServletRequest http) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        if (request.recordedAt() == null) {
            throw new IllegalArgumentException("recordedAt is required");
        }
        if (request.recordedAt().isAfter(Instant.now().plusSeconds(300))) {
            throw new IllegalArgumentException("recordedAt cannot be in the future");
        }
        TreatmentProcessRecord record = new TreatmentProcessRecord();
        record.setPlant(plant);
        if (request.stageId() != null) {
            TreatmentStage stage = stages.findById(request.stageId())
                    .orElseThrow(() -> new NoSuchElementException("Stage not found: " + request.stageId()));
            record.setStage(stage);
        }
        record.setRecordedAt(request.recordedAt());
        record.setInfluentFlowM3h(request.influentFlowM3h());
        record.setEffluentFlowM3h(request.effluentFlowM3h());
        record.setPh(request.ph());
        record.setCodIn(request.codIn());
        record.setCodOut(request.codOut());
        record.setBodIn(request.bodIn());
        record.setBodOut(request.bodOut());
        record.setTssIn(request.tssIn());
        record.setTssOut(request.tssOut());
        record.setDissolvedOxygen(request.dissolvedOxygen());
        record.setEnergyKwh(request.energyKwh());
        record.setChemicalDoseKg(request.chemicalDoseKg());
        record.setNotes(request.notes());
        record.setSynthetic(false);
        TreatmentProcessRecord saved = records.save(record);
        auditService.record(principal.getUsername(), "USER", "PROCESS_RECORD_CREATED", "TreatmentProcessRecord",
                String.valueOf(saved.getId()), Map.of("plantId", plantId), http.getRemoteAddr());
        return processService.toDto(saved);
    }
}
