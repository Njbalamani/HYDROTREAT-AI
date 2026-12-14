# Database Design

## Overview

- Production target: PostgreSQL 16.
- Test target: H2 in PostgreSQL compatibility mode.
- Migration: `backend/src/main/resources/db/migration/V1__schema.sql`.
- Mapping validation: Hibernate `ddl-auto: validate`.
- Timestamps: `timestamptz`, treated as UTC.
- Identifiers: `BIGSERIAL` primary keys.
- JSON payloads: text columns used for metadata, explanations, summaries, and findings.

## ER Diagram

```mermaid
erDiagram
  TREATMENT_PLANT ||--o{ TREATMENT_STAGE : contains
  TREATMENT_STAGE ||--o{ PROCESS_UNIT : contains
  TREATMENT_PLANT ||--o{ SENSOR : owns
  PROCESS_UNIT ||--o{ SENSOR : hosts
  DEVICE ||--o{ SENSOR : publishes
  SENSOR ||--o{ SENSOR_READING : measures
  SENSOR ||--o{ SENSOR_HOURLY : aggregates
  PROCESS_UNIT ||--o{ EQUIPMENT : includes
  EQUIPMENT ||--o{ MAINTENANCE_ORDER : requires
  TREATMENT_PLANT ||--o{ PROCESS_RECORD : records
  TREATMENT_PLANT ||--o{ SLUDGE_RECORD : produces
  TREATMENT_PLANT ||--o{ ENVIRONMENTAL_INCIDENT : logs
  TREATMENT_PLANT ||--o{ COMPLIANCE_RULE : configures
  TREATMENT_PLANT ||--o{ WATER_SAMPLE : collects
  WATER_SAMPLE ||--o{ WATER_QUALITY_RESULT : contains
  COMPLIANCE_RULE ||--o{ WATER_QUALITY_RESULT : evaluates
  TREATMENT_PLANT ||--o{ COMPLIANCE_REPORT : generates
  TREATMENT_PLANT ||--o{ PROCESS_PREDICTION : stores
  TREATMENT_PLANT ||--o{ ALERT : raises
  DEVICE ||--o{ DEVICE_EVENT : emits
  APP_USER ||--o{ AUDIT_LOG : writes
```

## Tables and Key Fields

### `treatment_plant`

| Field | Type | Notes |
| --- | --- | --- |
| `id` | bigserial | Primary key |
| `code` | varchar(40) | Unique plant code |
| `name`, `location` | varchar | Facility identity |
| `jurisdiction` | varchar(80) | Demo jurisdiction is non-legal |
| `design_capacity_m3d` | double | Design capacity |
| `timezone` | varchar(64) | Defaults to UTC |
| `created_at`, `updated_at` | timestamptz | Audit timestamps |

### `treatment_stage`

| Field | Type | Notes |
| --- | --- | --- |
| `plant_id` | bigint | Cascade delete with plant |
| `code`, `name` | varchar | Stage identity |
| `stage_type` | varchar(40) | Screening, primary, biological, aeration, clarification, filtration, disinfection, sludge |
| `sequence_no` | integer | Unique per plant and positive |
| `target_efficiency` | double | Operational target, not a guarantee |

### `process_unit`

| Field | Type | Notes |
| --- | --- | --- |
| `stage_id` | bigint | Stage relationship |
| `code` | varchar(40) | Globally unique unit tag |
| `unit_type` | varchar(60) | Screen, clarifier, reactor, aeration tank, filter, channel, press |
| `glb_model_key` | varchar(80) | Frontend model selector |
| `capacity_m3` | double | Non-negative |
| `status` | varchar(30) | Operational, standby, maintenance, fault, offline |
| `layout_x/y/z` | double | Schematic digital-twin coordinates |
| `metadata_json` | text | Equipment-specific attributes |

### `equipment`

| Field | Type | Notes |
| --- | --- | --- |
| `process_unit_id` | bigint | Parent unit |
| `tag` | varchar(60) | Unique asset tag |
| `equipment_type` | varchar(60) | Pump, blower, scraper, UV bank, press |
| `status` | varchar(30) | Running, standby, maintenance, fault, decommissioned |
| `condition_score` | double | 0 to 100 |
| `runtime_hours` | double | Non-negative |
| `last_maintenance_at` | timestamptz | Used by failure-risk heuristic |

### `device`

| Field | Type | Notes |
| --- | --- | --- |
| `plant_id` | bigint | Facility ownership |
| `device_key` | varchar(80) | Unique machine identity |
| `secret_hash` | varchar(128) | Hashed secret, never plaintext storage |
| `firmware` | varchar(60) | Device firmware label |
| `status` | varchar(30) | Online, offline, decommissioned |
| `last_seen_at` | timestamptz | Updated on successful ingestion |

### `sensor`

| Field | Type | Notes |
| --- | --- | --- |
| `plant_id` | bigint | Required |
| `process_unit_id` | bigint | Optional placement |
| `device_id` | bigint | Optional telemetry owner |
| `tag` | varchar(80) | Unique sensor tag |
| `measurement_type` | varchar(50) | pH, temperature, turbidity, DO, conductivity, flow, COD, BOD, TSS, ammonia, nitrate, ORP, chlorine, sludge, energy |
| `unit` | varchar(30) | Engineering unit |
| `min_valid`, `max_valid` | double | Optional plausible range |
| `status` | varchar(30) | Active, inactive, calibration due |
| `calibration_due_at` | date | Calibration planning |

### `sensor_reading`

| Field | Type | Notes |
| --- | --- | --- |
| `sensor_id` | bigint | Required |
| `recorded_at` | timestamptz | Unique with sensor |
| `value` | double | Required |
| `quality_flag` | varchar(20) | Good, suspect, bad, missing |
| `source` | varchar(30) | Seed, API, MQTT, etc. |
| `synthetic` | boolean | Must remain true for generated data |
| `received_at` | timestamptz | Ingestion time |

Indexes:

- unique `(sensor_id, recorded_at)`;
- descending sensor/time index;
- BRIN index on `recorded_at`;
- partial index for non-good quality.

### `sensor_hourly`

| Field | Type | Notes |
| --- | --- | --- |
| `sensor_id`, `bucket_start` | bigint, timestamptz | Unique aggregate key |
| `avg_value`, `min_value`, `max_value`, `stddev_value` | double | Statistical rollup |
| `sample_count` | integer | Number of source readings |

### `water_sample`

| Field | Type | Notes |
| --- | --- | --- |
| `plant_id`, `stage_id`, `sensor_id` | bigint | Context |
| `sample_code` | varchar(60) | Unique |
| `sampled_at` | timestamptz | Collection time |
| `sampled_by` | varchar(120) | Human or system |
| `sampling_point` | varchar(160) | Required location |
| `sample_type` | varchar(40) | Grab, composite, continuous |

### `water_quality_result`

| Field | Type | Notes |
| --- | --- | --- |
| `sample_id` | bigint | Required sample |
| `parameter` | varchar(60) | Quality parameter |
| `value`, `unit` | double, varchar | Measurement |
| `method`, `laboratory` | varchar | Analytical context |
| `analyzed_at` | timestamptz | Analysis time |
| `result_status` | varchar(30) | Preliminary, final, rejected |
| `limit_status` | varchar(30) | Within limit, exceeded, unknown |

### `treatment_process_record`

| Field | Type | Notes |
| --- | --- | --- |
| `plant_id`, `stage_id` | bigint | Context |
| `recorded_at` | timestamptz | Snapshot time |
| `influent_flow_m3h`, `effluent_flow_m3h` | double | Hydraulic snapshot |
| `ph` | double | Process pH |
| `cod_in/out`, `bod_in/out`, `tss_in/out` | double | Influent and effluent concentrations |
| `dissolved_oxygen` | double | Aeration condition |
| `energy_kwh`, `chemical_dose_kg` | double | Resource use |
| `synthetic` | boolean | Demo data label |

### `process_prediction`

| Field | Type | Notes |
| --- | --- | --- |
| `plant_id`, `stage_id` | bigint | Context |
| `prediction_type` | varchar(40) | Water quality, anomaly, performance, discharge risk, trend |
| `model_name`, `model_version` | varchar | Provenance |
| `target_parameter`, `predicted_value`, `unit` | mixed | Primary output |
| `confidence` | double | 0 to 1 |
| `horizon_minutes` | integer | Forecast horizon |
| `features_json`, `explanation_json` | text | Inputs and explanations |
| `synthetic` | boolean | Advisory/demo marker |
| `reviewed`, `review_note` | boolean, text | Human review state |

### `sludge_record`

| Field | Type | Notes |
| --- | --- | --- |
| `record_type` | varchar(30) | Production, processing, storage, transport, disposal |
| `quantity_kg` | double | Non-negative |
| `dry_solids_pct` | double | 0 to 100 |
| `destination`, `contractor`, `transport_ref` | varchar | Chain of custody |
| `recorded_at` | timestamptz | Event time |

### `maintenance_order`

| Field | Type | Notes |
| --- | --- | --- |
| `equipment_id` | bigint | Asset |
| `code` | varchar(60) | Unique work order |
| `priority` | varchar(20) | Low to critical |
| `status` | varchar(30) | Open, scheduled, in progress, completed, cancelled |
| `reported_at`, `scheduled_at`, `completed_at` | timestamptz | Lifecycle |
| `downtime_minutes` | integer | Non-negative |
| `failure_risk_at_creation` | double | Transparent heuristic snapshot |

### `environmental_incident`

| Field | Type | Notes |
| --- | --- | --- |
| `code` | varchar(60) | Unique |
| `incident_type`, `severity` | varchar | Classification |
| `occurred_at`, `reported_at` | timestamptz | Event timeline |
| `description` | text | Required |
| `status` | varchar(30) | Open, investigating, resolved, closed |
| `corrective_action` | text | Response |
| `closed_at` | timestamptz | Closure time |

### `compliance_rule`

| Field | Type | Notes |
| --- | --- | --- |
| `parameter` | varchar(60) | Quality parameter |
| `min_value`, `max_value` | double | At least one required |
| `unit`, `jurisdiction`, `legal_source` | varchar | Context |
| `effective_from`, `effective_to` | date | Validity |
| `rule_version` | varchar(40) | Version label |
| `active` | boolean | Current rule selection |

### `compliance_report`

| Field | Type | Notes |
| --- | --- | --- |
| `report_code` | varchar(60) | Unique |
| `period_start`, `period_end` | timestamptz | Valid period |
| `generated_at`, `generated_by` | timestamptz, varchar | Provenance |
| `status` | varchar(30) | Draft, pending review, approved, rejected |
| `summary_json`, `findings_json` | text | Report snapshot |
| `reviewed_by`, `reviewed_at`, `approval_notes` | mixed | Human review |

### `audit_log`

| Field | Type | Notes |
| --- | --- | --- |
| `actor`, `actor_type` | varchar | Identity |
| `action` | varchar(120) | Event name |
| `entity_type`, `entity_id` | varchar | Target |
| `detail_json` | text | Structured detail |
| `ip_address` | varchar(64) | Request origin |

### `app_user`

| Field | Type | Notes |
| --- | --- | --- |
| `username` | varchar(80) | Unique |
| `password_hash` | varchar(120) | BCrypt |
| `display_name` | varchar(120) | UI label |
| `role` | varchar(30) | Admin, engineer, operator, viewer |
| `enabled` | boolean | Account state |

### `device_event` and `alert`

Both capture operational events with type, severity, message, occurrence/creation time, and acknowledgement state. Alerts additionally support plant scope and source references.

## Migration Strategy

- Every schema change requires a new Flyway version file.
- Never edit a migration that has run in a shared environment.
- Test migrations against PostgreSQL, not only H2.
- Keep entity mappings aligned; startup fails if validation drifts.

## Data Retention

The backend retention scheduler deletes readings older than the configured retention window. Rollups should be retained beyond raw readings when long-term reporting is required.

## Backup

Back up PostgreSQL and model artifacts together. A restored prediction history without its model card loses provenance context.
