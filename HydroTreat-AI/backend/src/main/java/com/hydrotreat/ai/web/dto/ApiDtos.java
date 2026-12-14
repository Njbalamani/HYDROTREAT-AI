package com.hydrotreat.ai.web.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record SensorReadingDto(Long id, Long sensorId, String sensorTag, String measurementType,
                                   String unit, Double value, Instant recordedAt, String qualityFlag,
                                   boolean synthetic, String source) {
    }

    public record SensorStatsDto(Long sensorId, String sensorTag, String unit, Instant from, Instant to,
                                 long count, Double avg, Double min, Double max, Double lastValue,
                                 Instant lastRecordedAt) {
    }

    public record ProcessRecordDto(Long id, Long stageId, String stageCode, Instant recordedAt,
                                   Double influentFlowM3h, Double effluentFlowM3h, Double ph,
                                   Double codIn, Double codOut, Double bodIn, Double bodOut,
                                   Double tssIn, Double tssOut, Double dissolvedOxygen,
                                   Double energyKwh, Double chemicalDoseKg, boolean synthetic) {
    }

    public record EfficiencyDto(Long stageId, String stageCode, String stageName, Double codRemovalPct,
                                Double bodRemovalPct, Double tssRemovalPct, long records,
                                boolean estimated, Instant periodStart, Instant periodEnd) {
    }

    public record PredictionDto(Long id, Long plantId, Long stageId, String predictionType, String modelName,
                                String modelVersion, String targetParameter, Double predictedValue, String unit,
                                Double confidence, Integer horizonMinutes, Object features, Object explanation,
                                boolean synthetic, boolean reviewed, String reviewNote, Instant createdAt) {
    }

    public record PredictionRequest(Long stageId, Integer horizonMinutes, Map<String, Double> overrides) {
    }

    public record ProcessRecordRequest(Long stageId, Instant recordedAt, Double influentFlowM3h,
                                       Double effluentFlowM3h, Double ph, Double codIn, Double codOut,
                                       Double bodIn, Double bodOut, Double tssIn, Double tssOut,
                                       Double dissolvedOxygen, Double energyKwh, Double chemicalDoseKg,
                                       String notes) {
    }

    public record IncidentUpdateRequest(String status, String correctiveAction, String notes) {
    }

    public record MaintenanceDto(Long id, Long equipmentId, String equipmentTag, String code, String title,
                                 String description, String priority, String status, Instant reportedAt,
                                 Instant scheduledAt, Instant completedAt, String assignedTo,
                                 Integer downtimeMinutes, Double failureRiskAtCreation, String createdBy,
                                 String notes) {
    }

    public record MaintenanceRequest(String title, String description, String priority, Instant scheduledAt,
                                     String assignedTo, Integer downtimeMinutes, String notes) {
    }

    public record MaintenanceStatusRequest(String status, String assignedTo, Integer downtimeMinutes, String notes) {
    }

    public record EquipmentDto(Long id, String tag, String name, String equipmentType, String manufacturer,
                               String model, Object status, Double conditionScore, Double runtimeHours,
                               Instant lastMaintenanceAt, Double failureRisk, Long processUnitId,
                               String processUnitCode, String stageCode, long openWorkOrders) {
    }

    public record SludgeDto(Long id, Long stageId, String recordType, Double quantityKg, Double drySolidsPct,
                            String qualityParam, String destination, String contractor, String transportRef,
                            Instant recordedAt, String notes) {
    }

    public record SludgeRequest(Long stageId, String recordType, Double quantityKg, Double drySolidsPct,
                                String qualityParam, String destination, String contractor,
                                String transportRef, Instant recordedAt, String notes) {
    }

    public record RuleDto(Long id, Long plantId, String parameter, Double minValue, Double maxValue,
                          String unit, String jurisdiction, String legalSource, LocalDate effectiveFrom,
                          LocalDate effectiveTo, String ruleVersion, String notes, boolean active) {
    }

    public record RuleRequest(Long plantId, String parameter, Double minValue, Double maxValue, String unit,
                              String jurisdiction, String legalSource, LocalDate effectiveFrom,
                              LocalDate effectiveTo, String ruleVersion, String notes) {
    }

    public record ReportDto(Long id, Long plantId, String reportCode, Instant periodStart, Instant periodEnd,
                            Instant generatedAt, String generatedBy, String status, Object summary,
                            Object findings, String reviewedBy, Instant reviewedAt, String approvalNotes) {
    }

    public record ReportRequest(Instant periodStart, Instant periodEnd) {
    }

    public record ReviewRequest(String decision, String notes) {
    }

    public record SampleDto(Long id, String sampleCode, Long stageId, Long sensorId, Instant sampledAt,
                            String sampledBy, String samplingPoint, String sampleType, String notes) {
    }

    public record ResultDto(Long id, Long sampleId, String sampleCode, String parameter, Double value,
                            String unit, String method, String laboratory, Instant analyzedAt,
                            String resultStatus, String limitStatus, String notes) {
    }

    public record SampleRequest(Long stageId, Long sensorId, Instant sampledAt, String samplingPoint,
                                String sampleType, String notes) {
    }

    public record ResultRequest(String parameter, Double value, String unit, String method, String laboratory,
                                Instant analyzedAt, String resultStatus, String notes) {
    }

    public record IncidentDto(Long id, String code, String incidentType, String severity, Instant occurredAt,
                              Instant reportedAt, String description, String status, String correctiveAction,
                              String reportedBy, Instant closedAt) {
    }

    public record IncidentRequest(String incidentType, String severity, Instant occurredAt, String description,
                                  String correctiveAction, String reportedBy) {
    }

    public record AlertDto(Long id, Long plantId, String alertType, String severity, String message,
                           String sourceType, String sourceId, boolean acknowledged, String acknowledgedBy,
                           Instant acknowledgedAt, Instant createdAt) {
    }

    public record DeviceEventDto(Long id, Long deviceId, String deviceName, String eventType, String severity,
                                 String message, Instant occurredAt, boolean acknowledged, Instant acknowledgedAt) {
    }

    public record AuditDto(Long id, String actor, String actorType, String action, String entityType,
                           String entityId, Object detail, String ipAddress, Instant createdAt) {
    }

    public record DashboardDto(Long plantId, String plantName, Instant generatedAt, Map<String, Object> kpis,
                               List<EfficiencyDto> stagePerformance, Map<String, Object> energy,
                               Map<String, Object> compliance, Map<String, Object> devices,
                               List<AlertDto> alerts, List<PredictionDto> recentPredictions, String disclaimer) {
    }

    public record DeviceRequest(String name, String firmware) {
    }
}
