# Technical Architecture

## Technology Stack

| Layer | Technology | Version/Implementation |
| --- | --- | --- |
| Web console | React, TypeScript, Vite | React 18.3.1, TypeScript 5.7.2, Vite 6.0.5 |
| 3D visualization | Three.js, React Three Fiber, Drei | Three 0.170.0, R3F 8.17.10, Drei 9.117.3 |
| UI motion | Framer Motion, GSAP | Framer Motion 11.15.0, GSAP 3.12.5 |
| API | Java, Spring Boot | Java 21, Spring Boot 3.4.1 |
| Security | Spring Security, JWT, BCrypt | HS256, bearer JWT, role annotations |
| Persistence | PostgreSQL, Spring Data JPA, Flyway | PostgreSQL 16 target, H2 for tests |
| Messaging | MQTT via Eclipse Paho | Mosquitto broker in Compose |
| Real time | Spring WebSocket | `/ws/telemetry` |
| AI | Python, FastAPI, PyTorch, scikit-learn | Python 3.12, FastAPI, PyTorch CPU, scikit-learn |
| Containers | Docker, Nginx | Backend, frontend, AI, simulator |
| Orchestration | Kubernetes | Deployments, services, ingress, PVC, secret, config map |

## Frontend

### Route and Page Model

```mermaid
flowchart LR
  login[LoginPage] --> dash[DashboardPage]
  dash --> twin[TwinPage]
  dash --> sensors[SensorsPage]
  dash --> predictions[PredictionsPage]
  dash --> equipment[EquipmentPage]
  dash --> sludge[SludgePage]
  dash --> compliance[CompliancePage]
  dash --> incidents[IncidentsPage]
  dash --> audit[AuditPage]
```

### State Boundaries

- `AuthProvider` restores the session token and user from local storage, validates the session with `/api/auth/me`, and exposes login/logout.
- `PlantProvider` loads available plants, persists the selected plant identifier, and triggers dependent page reloads.
- `useAsync` handles loading, error, and cancellation for page-level requests.
- `useTelemetry` opens the authenticated WebSocket, exposes connection state, and reconnects after five seconds.
- `useClock` supports relative time and live status labels.

### API Client

`frontend/src/api.ts` is the single network boundary. It:

- prefixes requests with `/api`;
- adds `Authorization: Bearer <token>`;
- parses JSON errors into `ApiError`;
- clears the local session on 401;
- constructs the WebSocket URL from the current browser origin.

### Styling and Presentation

`styles.css` defines the design system:

- deep navy background layers;
- aqua and cyan active states;
- teal success and amber/red caution states;
- glassy panels and subtle scan-line atmosphere;
- responsive navigation and data grids;
- accessible focus states.

The design avoids Bootstrap and external UI kits.

### Digital Twin Rendering

- `TwinPage.tsx` requests `/api/plants/{id}/twin`.
- Each stage renders a process-unit group.
- `useGLTF('/models/tank.glb')` loads a generated model.
- Sensor beacons derive position from process-unit layout metadata.
- A camera rig interpolates toward selected stage anchors.
- The 3D view is schematic and does not claim physical simulation.

## Backend

### Request Pipeline

```mermaid
flowchart LR
  req[HTTP request] --> security[Security filters]
  security --> rate[Rate limit filter]
  rate --> controller[Controller]
  controller --> service[Service]
  service --> repo[Repository]
  repo --> db[(Database)]
  service --> dto[Response DTO]
  dto --> client[Client]
```

### Security Pipeline

- `JwtAuthenticationFilter` resolves bearer tokens for human users.
- `DeviceAuthenticationFilter` protects `/api/ingest/*` using device headers.
- `RateLimitFilter` applies the configured per-client request window.
- Method-level `@PreAuthorize` enforces role boundaries.
- CORS uses the configured origin list.
- Authentication and workflow actions are written to `audit_log`.

### Service Responsibilities

| Service | Responsibility |
| --- | --- |
| `IngestionService` | Sensor ownership, range check, duplicate detection, reading storage, alerting, WebSocket publish |
| `SensorService` | Sensor cards, readings, recent statistics |
| `ProcessService` | Process snapshots, efficiency history, performance index |
| `PlantTwinService` | Stage, unit, sensor, flow, and camera-anchor response |
| `DashboardService` | Plant KPI aggregation, alerts, recent predictions |
| `ComplianceService` | Rules, samples, results, reports, review state |
| `PredictionService` | AI request orchestration, persistence, review |
| `MaintenanceService` | Equipment, condition, failure-risk heuristic, work orders |
| `AlertService` | Alert listing and acknowledgement |
| `AuditService` | Security and workflow audit persistence |

### Ingestion Rules

1. Resolve the authenticated device.
2. Find the sensor by tag.
3. Require the sensor to belong to that device.
4. Default missing timestamp to now.
5. Reject duplicate `(sensor, timestamp)`.
6. Compare the value with sensor min/max.
7. Mark out-of-range values and raise an alert.
8. Store source, quality flag, and synthetic label.
9. Publish the reading to WebSocket clients.
10. Touch device last-seen status.

### Schedulers

- Device health marks stale devices offline.
- Rollup builds hourly sensor aggregates.
- Retention removes old readings according to configured days.

The schedulers assume one active backend process. Production multi-replica deployment requires leadership election or a dedicated worker.

## AI Engine

### Request Flow

```mermaid
sequenceDiagram
  participant UI as React console
  participant BE as Spring Boot
  participant AI as FastAPI
  participant REG as Model registry
  participant DB as PostgreSQL
  UI->>BE: POST /api/plants/{id}/predictions/{type}
  BE->>BE: Validate user and build feature request
  BE->>AI: POST /v1/predict/{type}
  AI->>REG: Load or train models
  REG-->>AI: Artifacts
  AI-->>BE: Predictions, explanations, confidence, disclaimer
  BE->>DB: Persist advisory prediction
  BE-->>UI: Prediction record
```

### Feature Contract

Required feature names:

`ph`, `temperature_c`, `turbidity_ntu`, `dissolved_oxygen_mg_l`, `conductivity_us_cm`, `flow_rate_m3h`, `cod_in_mg_l`, `bod_in_mg_l`, `tss_in_mg_l`, `ammonia_n_mg_l`, `energy_kwh`, `chemical_dose_kg`, `inflow_m3h`, `hour_of_day`, `day_of_week`.

Missing hour/day fields can be derived. Other missing values are handled by the AI defaults defined in `features.py`, but the frontend supplies a complete operational vector.

### Model Artifacts

| Artifact | Purpose |
| --- | --- |
| `water_quality.pt` | PyTorch multilayer perceptron |
| `performance.joblib` | Removal efficiency and index regressor |
| `anomaly.joblib` | Isolation-based anomaly model |
| `discharge_risk.joblib` | Risk classifier |
| `trend.joblib` | Short COD trend regressor |
| `model_card.json` | Model metadata and holdout metrics |

## Database

The schema has 22 domain tables plus user and audit tables. Flyway creates it; Hibernate validates entity mappings.

Key engineering rules:

- unique device keys;
- globally unique sensor tags;
- unique reading timestamps per sensor;
- explicit foreign keys;
- indexed time-series queries;
- synthetic flags and source fields;
- quality flags for measurement trust.

## Deployment

The same application contract works in three modes:

| Mode | Frontend | Backend | AI | Database |
| --- | --- | --- | --- | --- |
| Local Vite + JVM | Vite `5173` | Spring Boot `8080` | Uvicorn `8000` | PostgreSQL or external |
| Compose | Nginx `3000` | Container `8080` | Container `8000` | PostgreSQL container |
| Kubernetes | Frontend service and ingress | Backend deployment | AI deployment | PostgreSQL deployment |

## Cross-Cutting Concerns

### Error Handling

- Backend global handler maps validation, not-found, conflict, auth, and AI-unavailable errors.
- Frontend presents `ErrorPanel` with retry behavior on page-level failures.
- AI service returns structured validation errors.

### Logging

- Backend uses SLF4J categories; security detail is limited.
- AI service logs lifecycle and model readiness.
- Simulator prints device, status, and result counts.

### Observability Gaps

- No Prometheus scrape configuration or dashboards.
- No distributed tracing.
- No structured frontend error reporting.
- No alert delivery beyond in-app records.

## Operational Constraints

- Demo secrets must be replaced.
- MQTT is open in the supplied broker configuration.
- Full browser E2E and container runtime were not executed because the Docker daemon was unavailable in the current environment.
- The 3D model is schematic.
- AI metrics are synthetic-data metrics.
