-- HYDROTREAT AI - core schema (PostgreSQL)
-- All timestamps are stored in UTC (timestamptz).

CREATE TABLE treatment_plant (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(40)  NOT NULL UNIQUE,
    name                VARCHAR(160) NOT NULL,
    location            VARCHAR(200),
    jurisdiction        VARCHAR(80),
    design_capacity_m3d DOUBLE PRECISION,
    timezone            VARCHAR(64)  NOT NULL DEFAULT 'UTC',
    description         TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE treatment_stage (
    id                 BIGSERIAL PRIMARY KEY,
    plant_id           BIGINT       NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    code               VARCHAR(40)  NOT NULL,
    name               VARCHAR(160) NOT NULL,
    stage_type         VARCHAR(40)  NOT NULL,
    sequence_no        INTEGER      NOT NULL,
    description        TEXT,
    target_efficiency  DOUBLE PRECISION,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_stage_plant_code UNIQUE (plant_id, code),
    CONSTRAINT uq_stage_plant_seq UNIQUE (plant_id, sequence_no),
    CONSTRAINT ck_stage_seq_positive CHECK (sequence_no > 0)
);

CREATE TABLE process_unit (
    id           BIGSERIAL PRIMARY KEY,
    stage_id     BIGINT       NOT NULL REFERENCES treatment_stage(id) ON DELETE CASCADE,
    code         VARCHAR(40)  NOT NULL UNIQUE,
    name         VARCHAR(160) NOT NULL,
    unit_type    VARCHAR(60)  NOT NULL,
    model_ref    VARCHAR(120),
    glb_model_key VARCHAR(80) DEFAULT 'tank',
    capacity_m3  DOUBLE PRECISION,
    status       VARCHAR(30)  NOT NULL DEFAULT 'OPERATIONAL',
    layout_x     DOUBLE PRECISION NOT NULL DEFAULT 0,
    layout_y     DOUBLE PRECISION NOT NULL DEFAULT 0,
    layout_z     DOUBLE PRECISION NOT NULL DEFAULT 0,
    metadata_json TEXT,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_unit_capacity CHECK (capacity_m3 IS NULL OR capacity_m3 >= 0)
);

CREATE TABLE equipment (
    id                  BIGSERIAL PRIMARY KEY,
    process_unit_id     BIGINT       NOT NULL REFERENCES process_unit(id) ON DELETE CASCADE,
    tag                 VARCHAR(60)  NOT NULL UNIQUE,
    name                VARCHAR(160) NOT NULL,
    equipment_type      VARCHAR(60)  NOT NULL,
    manufacturer        VARCHAR(120),
    model               VARCHAR(120),
    installed_at        DATE,
    status              VARCHAR(30)  NOT NULL DEFAULT 'RUNNING',
    condition_score     DOUBLE PRECISION NOT NULL DEFAULT 100,
    runtime_hours       DOUBLE PRECISION NOT NULL DEFAULT 0,
    last_maintenance_at TIMESTAMPTZ,
    metadata_json       TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_equipment_condition CHECK (condition_score >= 0 AND condition_score <= 100),
    CONSTRAINT ck_equipment_runtime CHECK (runtime_hours >= 0)
);

CREATE TABLE device (
    id             BIGSERIAL PRIMARY KEY,
    plant_id       BIGINT       NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    device_key     VARCHAR(80)  NOT NULL UNIQUE,
    name           VARCHAR(160) NOT NULL,
    secret_hash    VARCHAR(128) NOT NULL,
    firmware       VARCHAR(60),
    status         VARCHAR(30)  NOT NULL DEFAULT 'OFFLINE',
    last_seen_at   TIMESTAMPTZ,
    registered_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE sensor (
    id                  BIGSERIAL PRIMARY KEY,
    plant_id            BIGINT       NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    process_unit_id     BIGINT       REFERENCES process_unit(id) ON DELETE SET NULL,
    device_id           BIGINT       REFERENCES device(id) ON DELETE SET NULL,
    tag                 VARCHAR(80)  NOT NULL UNIQUE,
    name                VARCHAR(160) NOT NULL,
    measurement_type    VARCHAR(50)  NOT NULL,
    unit                VARCHAR(30)  NOT NULL,
    min_valid           DOUBLE PRECISION,
    max_valid           DOUBLE PRECISION,
    status              VARCHAR(30)  NOT NULL DEFAULT 'ACTIVE',
    calibration_due_at  DATE,
    metadata_json       TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_sensor_range CHECK (min_valid IS NULL OR max_valid IS NULL OR min_valid < max_valid)
);

CREATE TABLE sensor_reading (
    id           BIGSERIAL PRIMARY KEY,
    sensor_id    BIGINT       NOT NULL REFERENCES sensor(id) ON DELETE CASCADE,
    recorded_at  TIMESTAMPTZ  NOT NULL,
    value        DOUBLE PRECISION NOT NULL,
    quality_flag VARCHAR(20)  NOT NULL DEFAULT 'GOOD',
    source       VARCHAR(30)  NOT NULL DEFAULT 'SEED',
    synthetic    BOOLEAN      NOT NULL DEFAULT FALSE,
    received_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_reading_sensor_time ON sensor_reading (sensor_id, recorded_at);
CREATE INDEX idx_reading_sensor_time ON sensor_reading (sensor_id, recorded_at DESC);
CREATE INDEX idx_reading_time_brin ON sensor_reading USING BRIN (recorded_at) WITH (pages_per_range = 64);
CREATE INDEX idx_reading_low_quality ON sensor_reading (quality_flag) WHERE quality_flag <> 'GOOD';

CREATE TABLE sensor_hourly (
    id           BIGSERIAL PRIMARY KEY,
    sensor_id    BIGINT NOT NULL REFERENCES sensor(id) ON DELETE CASCADE,
    bucket_start TIMESTAMPTZ NOT NULL,
    avg_value    DOUBLE PRECISION NOT NULL,
    min_value    DOUBLE PRECISION NOT NULL,
    max_value    DOUBLE PRECISION NOT NULL,
    stddev_value DOUBLE PRECISION,
    sample_count INTEGER NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_hourly_sensor_bucket UNIQUE (sensor_id, bucket_start)
);
CREATE INDEX idx_hourly_bucket ON sensor_hourly (bucket_start DESC);

CREATE TABLE water_sample (
    id            BIGSERIAL PRIMARY KEY,
    plant_id      BIGINT       NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    stage_id      BIGINT       REFERENCES treatment_stage(id) ON DELETE SET NULL,
    sensor_id     BIGINT       REFERENCES sensor(id) ON DELETE SET NULL,
    sample_code   VARCHAR(60)  NOT NULL UNIQUE,
    sampled_at    TIMESTAMPTZ  NOT NULL,
    sampled_by    VARCHAR(120),
    sampling_point VARCHAR(160) NOT NULL,
    sample_type   VARCHAR(40)  NOT NULL,
    notes         TEXT,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_sample_plant_time ON water_sample (plant_id, sampled_at DESC);

CREATE TABLE water_quality_result (
    id           BIGSERIAL PRIMARY KEY,
    sample_id    BIGINT       NOT NULL REFERENCES water_sample(id) ON DELETE CASCADE,
    parameter    VARCHAR(60)  NOT NULL,
    value        DOUBLE PRECISION NOT NULL,
    unit         VARCHAR(30)  NOT NULL,
    method       VARCHAR(120),
    laboratory   VARCHAR(160),
    analyzed_at  TIMESTAMPTZ  NOT NULL,
    result_status VARCHAR(30) NOT NULL DEFAULT 'PRELIMINARY',
    limit_status VARCHAR(30)  NOT NULL DEFAULT 'UNKNOWN',
    notes        TEXT,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_result_sample ON water_quality_result (sample_id);
CREATE INDEX idx_result_parameter_time ON water_quality_result (parameter, analyzed_at DESC);

CREATE TABLE treatment_process_record (
    id                 BIGSERIAL PRIMARY KEY,
    plant_id           BIGINT NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    stage_id           BIGINT REFERENCES treatment_stage(id) ON DELETE SET NULL,
    recorded_at        TIMESTAMPTZ NOT NULL,
    influent_flow_m3h  DOUBLE PRECISION,
    effluent_flow_m3h  DOUBLE PRECISION,
    ph                 DOUBLE PRECISION,
    cod_in             DOUBLE PRECISION,
    cod_out            DOUBLE PRECISION,
    bod_in             DOUBLE PRECISION,
    bod_out            DOUBLE PRECISION,
    tss_in             DOUBLE PRECISION,
    tss_out            DOUBLE PRECISION,
    dissolved_oxygen   DOUBLE PRECISION,
    energy_kwh         DOUBLE PRECISION,
    chemical_dose_kg   DOUBLE PRECISION,
    notes              TEXT,
    synthetic          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_process_plant_time ON treatment_process_record (plant_id, recorded_at DESC);
CREATE INDEX idx_process_stage_time ON treatment_process_record (stage_id, recorded_at DESC);

CREATE TABLE process_prediction (
    id               BIGSERIAL PRIMARY KEY,
    plant_id         BIGINT NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    stage_id         BIGINT REFERENCES treatment_stage(id) ON DELETE SET NULL,
    prediction_type  VARCHAR(40) NOT NULL,
    model_name       VARCHAR(120) NOT NULL,
    model_version    VARCHAR(60) NOT NULL,
    target_parameter VARCHAR(60),
    predicted_value  DOUBLE PRECISION,
    unit             VARCHAR(30),
    confidence       DOUBLE PRECISION,
    horizon_minutes  INTEGER,
    features_json    TEXT,
    explanation_json TEXT,
    synthetic        BOOLEAN NOT NULL DEFAULT TRUE,
    reviewed         BOOLEAN NOT NULL DEFAULT FALSE,
    review_note      TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_pred_conf CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1))
);
CREATE INDEX idx_prediction_plant_time ON process_prediction (plant_id, created_at DESC);

CREATE TABLE sludge_record (
    id               BIGSERIAL PRIMARY KEY,
    plant_id         BIGINT NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    stage_id         BIGINT REFERENCES treatment_stage(id) ON DELETE SET NULL,
    record_type      VARCHAR(30) NOT NULL,
    quantity_kg      DOUBLE PRECISION NOT NULL,
    dry_solids_pct   DOUBLE PRECISION,
    quality_param    VARCHAR(120),
    destination      VARCHAR(200),
    contractor       VARCHAR(160),
    transport_ref    VARCHAR(80),
    recorded_at      TIMESTAMPTZ NOT NULL,
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_sludge_qty CHECK (quantity_kg >= 0),
    CONSTRAINT ck_sludge_ds CHECK (dry_solids_pct IS NULL OR (dry_solids_pct >= 0 AND dry_solids_pct <= 100))
);
CREATE INDEX idx_sludge_plant_time ON sludge_record (plant_id, recorded_at DESC);

CREATE TABLE maintenance_order (
    id                     BIGSERIAL PRIMARY KEY,
    equipment_id           BIGINT NOT NULL REFERENCES equipment(id) ON DELETE CASCADE,
    code                   VARCHAR(60) NOT NULL UNIQUE,
    title                  VARCHAR(200) NOT NULL,
    description            TEXT,
    priority               VARCHAR(20) NOT NULL,
    status                 VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    reported_at            TIMESTAMPTZ NOT NULL,
    scheduled_at           TIMESTAMPTZ,
    completed_at           TIMESTAMPTZ,
    assigned_to            VARCHAR(120),
    downtime_minutes       INTEGER,
    failure_risk_at_creation DOUBLE PRECISION,
    created_by             VARCHAR(120),
    notes                  TEXT,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_wo_downtime CHECK (downtime_minutes IS NULL OR downtime_minutes >= 0)
);
CREATE INDEX idx_wo_status ON maintenance_order (status);
CREATE INDEX idx_wo_equipment_time ON maintenance_order (equipment_id, reported_at DESC);

CREATE TABLE environmental_incident (
    id               BIGSERIAL PRIMARY KEY,
    plant_id         BIGINT NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    code             VARCHAR(60) NOT NULL UNIQUE,
    incident_type    VARCHAR(80) NOT NULL,
    severity         VARCHAR(20) NOT NULL,
    occurred_at      TIMESTAMPTZ NOT NULL,
    reported_at      TIMESTAMPTZ NOT NULL,
    description      TEXT NOT NULL,
    status           VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    corrective_action TEXT,
    reported_by      VARCHAR(120),
    closed_at        TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_incident_plant_time ON environmental_incident (plant_id, occurred_at DESC);

CREATE TABLE compliance_rule (
    id             BIGSERIAL PRIMARY KEY,
    plant_id       BIGINT REFERENCES treatment_plant(id) ON DELETE CASCADE,
    parameter      VARCHAR(60) NOT NULL,
    min_value      DOUBLE PRECISION,
    max_value      DOUBLE PRECISION,
    unit           VARCHAR(30) NOT NULL,
    jurisdiction   VARCHAR(120) NOT NULL,
    legal_source   VARCHAR(400) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to   DATE,
    rule_version   VARCHAR(40) NOT NULL,
    notes          TEXT,
    active         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_rule_bounds CHECK (min_value IS NOT NULL OR max_value IS NOT NULL),
    CONSTRAINT ck_rule_order CHECK (min_value IS NULL OR max_value IS NULL OR min_value < max_value)
);
CREATE INDEX idx_rule_parameter ON compliance_rule (parameter, active);

CREATE TABLE compliance_report (
    id              BIGSERIAL PRIMARY KEY,
    plant_id        BIGINT NOT NULL REFERENCES treatment_plant(id) ON DELETE CASCADE,
    report_code     VARCHAR(60) NOT NULL UNIQUE,
    period_start    TIMESTAMPTZ NOT NULL,
    period_end      TIMESTAMPTZ NOT NULL,
    generated_at    TIMESTAMPTZ NOT NULL,
    generated_by    VARCHAR(120) NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    summary_json    TEXT,
    findings_json   TEXT,
    reviewed_by     VARCHAR(120),
    reviewed_at     TIMESTAMPTZ,
    approval_notes  TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_report_period CHECK (period_start < period_end)
);
CREATE INDEX idx_report_plant ON compliance_report (plant_id, generated_at DESC);

CREATE TABLE audit_log (
    id           BIGSERIAL PRIMARY KEY,
    actor        VARCHAR(120) NOT NULL,
    actor_type   VARCHAR(40) NOT NULL,
    action       VARCHAR(120) NOT NULL,
    entity_type  VARCHAR(80),
    entity_id    VARCHAR(80),
    detail_json  TEXT,
    ip_address   VARCHAR(64),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_created ON audit_log (created_at DESC);
CREATE INDEX idx_audit_actor ON audit_log (actor, created_at DESC);

CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(80) NOT NULL UNIQUE,
    password_hash VARCHAR(120) NOT NULL,
    display_name  VARCHAR(120) NOT NULL,
    role          VARCHAR(30) NOT NULL,
    enabled       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE device_event (
    id               BIGSERIAL PRIMARY KEY,
    device_id        BIGINT NOT NULL REFERENCES device(id) ON DELETE CASCADE,
    event_type       VARCHAR(60) NOT NULL,
    severity         VARCHAR(20) NOT NULL,
    message          VARCHAR(400) NOT NULL,
    occurred_at      TIMESTAMPTZ NOT NULL,
    acknowledged     BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_at  TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_device_event_time ON device_event (device_id, occurred_at DESC);

CREATE TABLE alert (
    id               BIGSERIAL PRIMARY KEY,
    plant_id         BIGINT REFERENCES treatment_plant(id) ON DELETE CASCADE,
    alert_type       VARCHAR(60) NOT NULL,
    severity         VARCHAR(20) NOT NULL,
    message          VARCHAR(500) NOT NULL,
    source_type      VARCHAR(60),
    source_id        VARCHAR(80),
    acknowledged     BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_by  VARCHAR(120),
    acknowledged_at  TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_alert_created ON alert (created_at DESC);
CREATE INDEX idx_alert_open ON alert (acknowledged) WHERE acknowledged = FALSE;
