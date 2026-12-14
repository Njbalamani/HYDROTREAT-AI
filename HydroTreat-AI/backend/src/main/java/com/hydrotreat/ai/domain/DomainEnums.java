package com.hydrotreat.ai.domain;

public final class DomainEnums {

    private DomainEnums() {
    }

    public enum Role {
        ADMIN, ENGINEER, OPERATOR, VIEWER
    }

    public enum DeviceStatus {
        ONLINE, OFFLINE, DECOMMISSIONED
    }

    public enum EquipmentStatus {
        RUNNING, STANDBY, MAINTENANCE, FAULT, DECOMMISSIONED
    }

    public enum UnitStatus {
        OPERATIONAL, STANDBY, MAINTENANCE, FAULT, OFFLINE
    }

    public enum StageType {
        INLET_SCREENING,
        PRIMARY_TREATMENT,
        BIOLOGICAL_TREATMENT,
        AERATION,
        SECONDARY_CLARIFICATION,
        FILTRATION,
        DISINFECTION,
        SLUDGE_PROCESSING
    }

    public enum MeasurementType {
        PH,
        TEMPERATURE,
        TURBIDITY,
        DISSOLVED_OXYGEN,
        CONDUCTIVITY,
        FLOW_RATE,
        COD,
        BOD,
        TSS,
        AMMONIA_N,
        NITRATE_N,
        ORP,
        CHLORINE_RESIDUAL,
        SLUDGE_LEVEL,
        ENERGY
    }

    public enum QualityFlag {
        GOOD, SUSPECT, BAD, MISSING
    }

    public enum MaintenanceStatus {
        OPEN, SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
    }

    public enum Priority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum IncidentStatus {
        OPEN, INVESTIGATING, RESOLVED, CLOSED
    }

    public enum ReportStatus {
        DRAFT, PENDING_REVIEW, APPROVED, REJECTED
    }

    public enum SludgeRecordType {
        PRODUCTION, PROCESSING, STORAGE, TRANSPORT, DISPOSAL
    }

    public enum ResultStatus {
        PRELIMINARY, FINAL, REJECTED
    }

    public enum LimitStatus {
        WITHIN_LIMIT, EXCEEDED, UNKNOWN
    }

    public enum PredictionType {
        WATER_QUALITY, ANOMALY, PERFORMANCE, DISCHARGE_RISK, TREND
    }

    public enum SampleType {
        GRAB, COMPOSITE, CONTINUOUS
    }

    public enum SensorStatus {
        ACTIVE, INACTIVE, CALIBRATION_DUE
    }
}
