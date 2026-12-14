# Process Monitoring

## Monitoring Scope

HYDROTREAT AI monitors treatment process snapshots, sensor telemetry, equipment condition, maintenance work, predictions, and alerts.

## Monitoring Pipeline

```mermaid
flowchart LR
  DEVICE[Sensor/device] --> INGEST[Ingestion service]
  INGEST --> READING[(sensor_reading)]
  INGEST --> WS[WebSocket]
  INGEST --> ALERT[Alert service]
  READING --> ROLLUP[Hourly rollup]
  PROCESS[Process records] --> CALC[Removal and index]
  EQUIP[Equipment] --> RISK[Failure risk]
  CALC --> DASH[Dashboard]
  RISK --> DASH
  ALERT --> DASH
  PRED[Predictions] --> DASH
```

## Dashboard

The dashboard aggregates:

- plant identity and capacity;
- current influent and effluent flow;
- pH;
- influent and effluent COD, BOD, and TSS;
- dissolved oxygen;
- energy and chemical dose;
- removal percentages;
- composite performance index;
- active alerts;
- device summary;
- recent predictions;
- maintenance risk.

## Process Records

`POST /api/plants/{plantId}/process/records` stores a snapshot with:

- stage;
- recorded time;
- influent and effluent flow;
- pH;
- COD in/out;
- BOD in/out;
- TSS in/out;
- dissolved oxygen;
- energy;
- chemical dose;
- notes;
- synthetic flag.

Queries support recent records, latest snapshot, and efficiency history.

## Efficiency

Three removal percentages are calculated and presented:

- COD removal
- BOD removal
- TSS removal

The composite performance index is an operational heuristic using 45/35/20 weights. It is not a regulatory score.

## Equipment Monitoring

Equipment exposes:

- tag and asset type;
- manufacturer and model;
- install date;
- status;
- condition score;
- runtime hours;
- last maintenance time.

Failure risk combines condition, runtime, maintenance age, and open work orders.

## Maintenance

Work orders include:

- code and title;
- priority;
- status;
- reported, scheduled, and completed times;
- assignee;
- downtime;
- failure risk at creation;
- notes.

Statuses:

`OPEN`, `SCHEDULED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`.

## Alerts

```mermaid
sequenceDiagram
  participant Ing as Ingestion
  participant Alert as AlertRepository
  participant API as AlertController
  participant UI as Dashboard
  Ing->>Ing: Detect out-of-range value or risk
  Ing->>Alert: Save alert
  UI->>API: GET /api/alerts
  API-->>UI: Alert list
  UI->>API: PATCH /api/alerts/{id}/acknowledge
  API->>Alert: Update acknowledgement
```

Alert severity values are `LOW`, `MEDIUM`, `HIGH`, and `CRITICAL`. Acknowledgement records user and time.

No outbound notification provider is configured.

## Time-Series Views

The frontend supports:

- recent sensor history charts;
- status and quality indicators;
- hourly history endpoints;
- paginated raw readings;
- summary statistics.

## Rollups

The rollup scheduler writes hourly aggregates with average, minimum, maximum, standard deviation, and sample count. Rollups support longer-range views while raw readings remain available until retention removal.

## Retention

The retention scheduler deletes readings older than `READING_RETENTION_DAYS`, default 90 days. This is a demonstration retention policy and must be aligned with real regulatory and operational requirements before use.

## Device Health

The device health scheduler marks devices offline after the configured threshold, default 180 seconds. Device last-seen time updates on successful ingestion.

## Predictions in Monitoring

Predictions are advisory. They are displayed with confidence, explanation, review state, and disclaimer. They do not automatically change a process record or equipment state.

## Monitoring Gaps

- No dedicated process alarm rationalization.
- No custom alert rules engine.
- No multi-channel notifications.
- No scheduled report delivery.
- No SPC control charts.
- No data-quality dashboards beyond flags and status.
- No centralized metrics or traces.
