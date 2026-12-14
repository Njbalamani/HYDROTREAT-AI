# API Documentation

Base URL: `http://localhost:8080/api`

## Request Workflow

```mermaid
sequenceDiagram
  participant Client
  participant Security
  participant Controller
  participant Service
  participant DB as PostgreSQL
  Client->>Security: Request with JWT or device headers
  Security->>Security: Validate identity and role
  Security->>Controller: Authorized request
  Controller->>Service: Validated command/query
  Service->>DB: Read or write
  DB-->>Service: Result
  Service-->>Controller: DTO
  Controller-->>Client: JSON response
```

## Authentication

User endpoints require:

```http
Authorization: Bearer <jwt>
```

Login:

```http
POST /api/auth/login
Content-Type: application/json

{"username":"engineer","password":"HydroDemo!2026"}
```

Response:

```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "user": {
    "id": 2,
    "username": "engineer",
    "displayName": "Demo Engineer",
    "role": "ENGINEER"
  }
}
```

Other auth endpoints:

- `GET /api/auth/me`
- `POST /api/auth/logout`

Device ingestion requires:

```http
X-Device-Key: htk_simulator01
X-Device-Secret: hts_hydro_sim_secret_2026
```

## Plants and Dashboard

- `GET /api/plants`
- `GET /api/plants/{plantId}`
- `GET /api/plants/{plantId}/twin`
- `GET /api/plants/{plantId}/dashboard`

The digital-twin response contains plant metadata, stages, process-unit layout coordinates, sensors, flow links, camera anchors, latest reading time, and a synthetic/CFD disclaimer.

## Telemetry

- `POST /api/ingest/readings`
- `POST /api/ingest/batch`

Single-reading body:

```json
{
  "sensorTag": "SEN-PH-EFF",
  "recordedAt": "2026-12-13T14:30:00Z",
  "value": 7.08,
  "qualityFlag": "GOOD",
  "synthetic": true
}
```

Batch input is an array of the same object, maximum 100 readings. Timestamps must be unique per sensor. Sensors must be assigned to the authenticated device.

Live readings:

```text
ws://localhost:8080/ws/telemetry?token=<jwt>
```

## Sensors

- `GET /api/plants/{plantId}/sensors`
- `GET /api/sensors/{sensorId}`
- `GET /api/sensors/{sensorId}/readings?from=&to=&limit=`
- `GET /api/sensors/{sensorId}/readings/paged?from=&to=&page=&size=`
- `GET /api/sensors/{sensorId}/hourly?from=&to=`
- `GET /api/sensors/{sensorId}/stats?from=&to=`
- Sensor status values: `ACTIVE`, `INACTIVE`, `CALIBRATION_DUE`

## Process and Equipment

- `GET /api/plants/{plantId}/process/records`
- `GET /api/plants/{plantId}/process/latest`
- `GET /api/plants/{plantId}/process/efficiency`
- `POST /api/plants/{plantId}/process/records`
- `GET /api/plants/{plantId}/equipment`
- `GET /api/plants/{plantId}/maintenance-orders`
- `POST /api/equipment/{equipmentId}/maintenance-orders`
- `PATCH /api/maintenance-orders/{id}/status`

Equipment statuses: `RUNNING`, `STANDBY`, `MAINTENANCE`, `FAULT`, `DECOMMISSIONED`.

Maintenance statuses: `OPEN`, `SCHEDULED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`.

## Predictions

- `POST /api/plants/{plantId}/predictions/{type}`
- `GET /api/plants/{plantId}/predictions?limit=`
- `PATCH /api/predictions/{id}/review`
- `GET /api/ai/models`
- `GET /api/ai/health`

Types: `water-quality`, `anomaly`, `performance`, `discharge-risk`, `trend`.

The standalone AI service base URL is `http://localhost:8000`. Its contract is `POST /v1/predict/{type}` with `plantId`, `stageId`, `horizonMinutes`, `features`, and `requestedBy`.

Request body is passed to the prediction service:

```json
{
  "horizonMinutes": 60,
  "features": {
    "ph": 7.2,
    "temperature_c": 21.4,
    "turbidity_ntu": 6.2,
    "dissolved_oxygen_mg_l": 2.3,
    "conductivity_us_cm": 1460,
    "flow_rate_m3h": 1780,
    "cod_in_mg_l": 428,
    "bod_in_mg_l": 188,
    "tss_in_mg_l": 210,
    "ammonia_n_mg_l": 34,
    "energy_kwh": 1275,
    "chemical_dose_kg": 48,
    "inflow_m3h": 1810
  }
}
```

Predictions store advisory output, explanations, confidence, review state, and disclaimer text. They do not command equipment.

## Sludge

- `GET /api/plants/{plantId}/sludge`
- `POST /api/plants/{plantId}/sludge`
- `GET /api/plants/{plantId}/sludge/summary`

Sludge records include production, dry solids, disposal route, transport, cost, and synthetic/demo labels.

## Compliance

- `GET /api/plants/{plantId}/compliance/rules`
- `POST /api/compliance/rules`
- `PUT /api/compliance/rules/{id}`
- `PATCH /api/compliance/rules/{id}/deactivate`
- `GET /api/plants/{plantId}/compliance/samples`
- `POST /api/plants/{plantId}/compliance/samples`
- `POST /api/compliance/samples/{sampleId}/results`
- `GET /api/plants/{plantId}/compliance/results`
- `GET /api/plants/{plantId}/compliance/reports`
- `POST /api/plants/{plantId}/compliance/reports`
- `PATCH /api/compliance/reports/{id}/submit`
- `PATCH /api/compliance/reports/{id}/review`

Report statuses: `DRAFT`, `PENDING_REVIEW`, `APPROVED`, `REJECTED`.

Reports use configured demo rules only. They are not regulatory certifications.

## Incidents

- `GET /api/plants/{plantId}/incidents`
- `POST /api/plants/{plantId}/incidents`
- `PATCH /api/incidents/{id}`

Incident statuses: `OPEN`, `INVESTIGATING`, `RESOLVED`, `CLOSED`.

## Alerts and Audit

- `GET /api/alerts?plantId=&acknowledged=`
- `PATCH /api/alerts/{id}/acknowledge`
- `GET /api/audit?page=&size=`

Audit access is restricted to `ADMIN`.

## Devices

- `GET /api/plants/{plantId}/devices`
- `POST /api/plants/{plantId}/devices`
- `GET /api/plants/{plantId}/device-events`
- `GET /api/devices/events`

Device registration is `ADMIN` only and returns the one-time device secret.

## Errors

Errors use the Spring error body with `timestamp`, `status`, `error`, `message`, and `path`. Common statuses:

| Status | Meaning |
| --- | --- |
| 400 | Validation or domain input error |
| 401 | Missing or invalid user/device credentials |
| 403 | Role not permitted |
| 404 | Entity not found |
| 409 | Conflict, such as duplicate reading time |
| 429 | Rate limit exceeded |
| 503 | Prediction service unavailable |

