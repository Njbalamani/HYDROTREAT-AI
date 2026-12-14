package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.ComplianceRule;
import com.hydrotreat.ai.domain.DomainEnums.DeviceStatus;
import com.hydrotreat.ai.domain.DomainEnums.LimitStatus;
import com.hydrotreat.ai.domain.ProcessPrediction;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.domain.TreatmentProcessRecord;
import com.hydrotreat.ai.domain.WaterQualityResult;
import com.hydrotreat.ai.repository.AlertRepository;
import com.hydrotreat.ai.repository.ComplianceRuleRepository;
import com.hydrotreat.ai.repository.DeviceRepository;
import com.hydrotreat.ai.repository.MaintenanceOrderRepository;
import com.hydrotreat.ai.repository.ProcessPredictionRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.repository.WaterQualityResultRepository;
import com.hydrotreat.ai.web.dto.ApiDtos;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Service
public class DashboardService {

    private final TreatmentPlantRepository plants;
    private final ProcessService processService;
    private final DeviceRepository devices;
    private final AlertRepository alerts;
    private final AlertService alertService;
    private final MaintenanceOrderRepository workOrders;
    private final ComplianceRuleRepository rules;
    private final WaterQualityResultRepository results;
    private final ProcessPredictionRepository predictions;
    private final ObjectMapper objectMapper;

    public DashboardService(TreatmentPlantRepository plants, ProcessService processService, DeviceRepository devices,
                            AlertRepository alerts, AlertService alertService,
                            MaintenanceOrderRepository workOrders, ComplianceRuleRepository rules,
                            WaterQualityResultRepository results, ProcessPredictionRepository predictions,
                            ObjectMapper objectMapper) {
        this.plants = plants;
        this.processService = processService;
        this.devices = devices;
        this.alerts = alerts;
        this.alertService = alertService;
        this.workOrders = workOrders;
        this.rules = rules;
        this.results = results;
        this.predictions = predictions;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ApiDtos.DashboardDto dashboard(Long plantId) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new NoSuchElementException("Plant not found: " + plantId));
        Instant now = Instant.now();
        Instant dayAgo = now.minus(24, ChronoUnit.HOURS);
        Instant monthAgo = now.minus(30, ChronoUnit.DAYS);

        List<ApiDtos.EfficiencyDto> efficiency = processService.efficiencyForPlant(plantId, dayAgo, now);
        ApiDtos.ProcessRecordDto latest = processService.latest(plantId);

        double energyKwh = 0;
        double treatedM3 = 0;
        int energyRecords = 0;
        for (ApiDtos.ProcessRecordDto record : processService.records(plantId, dayAgo, now, null)) {
            if (record.energyKwh() != null) {
                energyKwh += record.energyKwh();
                energyRecords++;
            }
            if (record.effluentFlowM3h() != null) {
                treatedM3 += record.effluentFlowM3h();
            }
        }

        List<WaterQualityResult> recentResults = results.findBySamplePlantIdAndAnalyzedAtBetweenOrderByAnalyzedAtAsc(
                plantId, monthAgo, now);
        long within = recentResults.stream().filter(r -> r.getLimitStatus() == LimitStatus.WITHIN_LIMIT).count();
        long exceeded = recentResults.stream().filter(r -> r.getLimitStatus() == LimitStatus.EXCEEDED).count();
        long unknown = recentResults.size() - within - exceeded;

        Map<String, Object> kpis = new LinkedHashMap<>();
        if (latest != null) {
            kpis.put("latestCodOut", latest.codOut());
            kpis.put("latestCodIn", latest.codIn());
            kpis.put("latestBodOut", latest.bodOut());
            kpis.put("latestTssOut", latest.tssOut());
            kpis.put("latestPh", latest.ph());
            kpis.put("latestDo", latest.dissolvedOxygen());
            kpis.put("latestInflowM3h", latest.influentFlowM3h());
            kpis.put("latestRecordedAt", latest.recordedAt());
            kpis.put("codRemovalPct", WaterQualityCalculator.removalPercent(latest.codIn(), latest.codOut()));
            kpis.put("bodRemovalPct", WaterQualityCalculator.removalPercent(latest.bodIn(), latest.bodOut()));
            kpis.put("tssRemovalPct", WaterQualityCalculator.removalPercent(latest.tssIn(), latest.tssOut()));
        } else {
            kpis.put("latestCodOut", null);
            kpis.put("latestRecordedAt", null);
        }
        kpis.put("designCapacityM3d", plant.getDesignCapacityM3d());
        kpis.put("energyKwh24h", WaterQualityCalculator.round(energyKwh, 1));
        kpis.put("energyRecords", energyRecords);
        kpis.put("energyPerM3", treatedM3 > 0 ? WaterQualityCalculator.round(energyKwh / treatedM3, 3) : null);
        kpis.put("openAlerts", alerts.countByAcknowledgedFalse());
        kpis.put("openWorkOrders", workOrders.countByStatus(com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus.OPEN)
                + workOrders.countByStatus(com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus.SCHEDULED)
                + workOrders.countByStatus(com.hydrotreat.ai.domain.DomainEnums.MaintenanceStatus.IN_PROGRESS));

        Map<String, Object> energy = new LinkedHashMap<>();
        energy.put("energyKwh24h", WaterQualityCalculator.round(energyKwh, 1));
        energy.put("energyPerM3", treatedM3 > 0 ? WaterQualityCalculator.round(energyKwh / treatedM3, 3) : null);
        energy.put("records", energyRecords);
        energy.put("unit", "kWh");

        Map<String, Object> compliance = new LinkedHashMap<>();
        compliance.put("resultsLast30d", recentResults.size());
        compliance.put("withinLimit", within);
        compliance.put("exceeded", exceeded);
        compliance.put("unknown", unknown);
        compliance.put("activeRules", rules.findActiveForPlant(plantId).size());
        compliance.put("note", "Calculated only from stored laboratory results mapped to configured demonstration thresholds. "
                + "Not a legal compliance determination.");

        Map<String, Object> deviceSummary = new LinkedHashMap<>();
        deviceSummary.put("total", devices.findByPlantIdOrderByNameAsc(plantId).size());
        deviceSummary.put("online", devices.findByPlantIdOrderByNameAsc(plantId).stream()
                .filter(d -> d.getStatus() == DeviceStatus.ONLINE).count());

        List<ApiDtos.AlertDto> alertDtos = alertService.list(plantId, false).stream().limit(10).toList();
        List<ApiDtos.PredictionDto> predictionDtos = predictions
                .findTop50ByPlantIdOrderByCreatedAtDesc(plantId).stream().limit(5)
                .map(this::toPredictionDto).toList();

        return new ApiDtos.DashboardDto(plantId, plant.getName(), now, kpis, efficiency, energy, compliance,
                deviceSummary, alertDtos, predictionDtos,
                "Operational summary built from stored plant records. Seeded data is synthetic and must not be "
                        + "used for regulatory reporting or automatic process control.");
    }

    private ApiDtos.PredictionDto toPredictionDto(ProcessPrediction p) {
        return new ApiDtos.PredictionDto(p.getId(), p.getPlant().getId(),
                p.getStage() == null ? null : p.getStage().getId(), p.getPredictionType().name(),
                p.getModelName(), p.getModelVersion(), p.getTargetParameter(), p.getPredictedValue(), p.getUnit(),
                p.getConfidence(), p.getHorizonMinutes(), parseJson(p.getFeaturesJson()),
                parseJson(p.getExplanationJson()), p.isSynthetic(), p.isReviewed(), p.getReviewNote(),
                p.getCreatedAt());
    }

    private Object parseJson(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Object.class);
        } catch (Exception e) {
            return Map.of("unparseable", true);
        }
    }
}
