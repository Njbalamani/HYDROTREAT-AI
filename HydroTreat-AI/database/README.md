# Database Design

HYDROTREAT AI uses PostgreSQL in production and H2 in the backend test profile. Flyway owns schema creation. Hibernate validates the schema at startup and does not generate tables.

The canonical migration is:

`backend/src/main/resources/db/migration/V1__schema.sql`

This directory contains the database design entry point and schema map. The migration stays inside the backend classpath so local builds, tests, and containers all use the same artifact.

## Entity Relationship Diagram

```mermaid
erDiagram
  TREATMENT_PLANT ||--o{ TREATMENT_STAGE : contains
  TREATMENT_PLANT ||--o{ SENSOR : owns
  TREATMENT_PLANT ||--o{ DEVICE : registers
  TREATMENT_PLANT ||--o{ EQUIPMENT : operates
  TREATMENT_PLANT ||--o{ PROCESS_RECORD : records
  TREATMENT_PLANT ||--o{ SLUDGE_RECORD : produces
  TREATMENT_PLANT ||--o{ ENVIRONMENTAL_INCIDENT : logs
  TREATMENT_PLANT ||--o{ COMPLIANCE_RULE : configures
  TREATMENT_PLANT ||--o{ WATER_SAMPLE : collects
  TREATMENT_PLANT ||--o{ COMPLIANCE_REPORT : generates
  TREATMENT_PLANT ||--o{ PREDICTION : stores
  TREATMENT_PLANT ||--o{ ALERT : raises
  TREATMENT_STAGE ||--o{ PROCESS_UNIT : contains
  TREATMENT_STAGE ||--o{ SENSOR : monitors
  PROCESS_UNIT ||--o{ EQUIPMENT : includes
  DEVICE ||--o{ SENSOR : publishes
  DEVICE ||--o{ DEVICE_EVENT : emits
  SENSOR ||--o{ SENSOR_READING : measures
  SENSOR ||--o{ SENSOR_HOURLY : rolls_up
  EQUIPMENT ||--o{ MAINTENANCE_ORDER : requires
  WATER_SAMPLE ||--o{ SAMPLE_RESULT : contains
  COMPLIANCE_RULE ||--o{ SAMPLE_RESULT : evaluates
  APP_USER ||--o{ AUDIT_LOG : writes
```

## Core Tables

| Table | Purpose | Key Constraints |
| --- | --- | --- |
| `treatment_plant` | Facility metadata | Unique plant code |
| `treatment_stage` | Ordered treatment train | Plant foreign key, sequence |
| `process_unit` | Physical/schematic unit | Stage foreign key, unique tag per stage |
| `sensor` | Measurement point | Device foreign key, valid range, calibration date |
| `sensor_reading` | Time-series observations | Unique `(sensor_id, recorded_at)` |
| `sensor_hourly` | Rollup history | Sensor and hour bucket |
| `device` | Telemetry gateway identity | Unique device key, secret hash, status |
| `device_event` | Device lifecycle events | Device foreign key, severity |
| `process_record` | Influent/effluent process snapshot | Plant foreign key, recorded timestamp |
| `equipment` | Rotating and process assets | Unit foreign key, condition/runtime |
| `maintenance_order` | Work management | Equipment foreign key, status |
| `sludge_record` | Sludge production and disposal | Plant and stage foreign keys |
| `environmental_incident` | Environmental event log | Plant foreign key, status |
| `compliance_rule` | Configurable demo thresholds | Plant, parameter, effective dates |
| `water_sample` | Laboratory sample header | Plant and stage foreign keys |
| `sample_result` | Parameter result and limit evaluation | Sample and rule foreign keys |
| `compliance_report` | Reviewable report snapshot | Plant foreign key, status |
| `prediction` | Advisory AI output | Plant foreign key, type, review state |
| `alert` | Operational alert | Plant foreign key, severity, acknowledgement |
| `app_user` | Human identity | Unique username, role |
| `audit_log` | Security and workflow trail | Actor, action, entity, timestamp |

## Data Integrity Rules

- All measurements retain units and timestamps.
- Simulated readings carry `synthetic = true`.
- Duplicate timestamps per sensor are rejected.
- Sensor ranges are stored with each sensor and enforced at ingestion.
- Quality flags are `GOOD`, `SUSPECT`, `BAD`, or `MISSING`.
- Device secrets are hashed; plaintext is returned only at registration.
- Reports and predictions include a disclaimer field.
- Demo compliance rules are explicitly labeled non-legal synthetic thresholds.

## Local Database

```powershell
docker compose up -d postgres
docker compose logs -f postgres
```

Default connection values are documented in `.env.example`. Flyway runs automatically when the backend starts.

## Reset Demo Data

```powershell
docker compose down -v
docker compose up -d postgres backend ai-engine frontend
```
