# System Architecture

## Purpose

This document describes the implemented system boundaries, runtime components, and communication paths. Detailed diagrams are collected in `ARCHITECTURE_DIAGRAMS.md`.

## High-Level Context

```mermaid
flowchart LR
  User[Operations user] -->|HTTPS| FE[React console]
  Sim[Telemetry simulator] -->|HTTP batch / MQTT| BE[Spring Boot backend]
  FE -->|REST + WebSocket| BE
  BE -->|JDBC| PG[(PostgreSQL)]
  BE -->|advisory inference| AI[FastAPI AI engine]
  BE -->|MQTT subscribe| MQ[(Mosquitto)]
  AI -->|model artifacts| ART[(Local model files)]
  BE -. provisioned, not integrated .-> RD[(Redis)]
```

## Service Boundaries

| Service | Owns | Does Not Own |
| --- | --- | --- |
| Frontend | Presentation, route protection UX, live display | Authorization decisions, persistence |
| Backend | Domain rules, persistence, auth, ingestion, audit | Model training, physical simulation |
| AI engine | Model loading, training, inference, explanations | Operational data persistence, equipment control |
| Simulator | Synthetic telemetry generation | Scientific validation, real sensor data |
| PostgreSQL | Durable relational state | Application authorization |
| Mosquitto | Telemetry message transport | Device authorization decisions |
| Redis | Provisioned cache infrastructure | Current backend behavior |

## Frontend Architecture

```mermaid
flowchart TB
  main[main.tsx] --> app[App.tsx]
  app --> auth[AuthProvider]
  app --> plant[PlantProvider]
  auth --> routes[Protected routes]
  plant --> pages[Pages]
  routes --> pages
  pages --> api[api.ts]
  pages --> hooks[hooks.ts]
  pages --> ui[components/ui.tsx]
  pages --> layout[components/Layout.tsx]
  hooks --> ws[WebSocket]
  api --> backend[Backend REST API]
```

Implemented routes:

- `/login`
- `/` dashboard
- `/twin`
- `/sensors`
- `/predictions`
- `/equipment`
- `/sludge`
- `/compliance`
- `/incidents`
- `/audit` for `ADMIN`

The frontend uses relative `/api` and `/ws` paths. Vite development and Nginx production preserve the same browser contract.

## Backend Architecture

```mermaid
flowchart LR
  filters[JWT / Device / Rate Limit filters] --> controllers[REST controllers]
  controllers --> services[Domain services]
  services --> repos[JPA repositories]
  repos --> db[(PostgreSQL)]
  services --> ai[AiClient]
  services --> ws[Telemetry WebSocket]
  mqtt[MQTT ingestion] --> services
  schedulers[Rollup / Retention / Device health] --> services
```

Backend packages:

| Package | Responsibility |
| --- | --- |
| `config` | Security, WebSocket, demo seeding |
| `domain` | JPA entities and enums |
| `repository` | Spring Data interfaces |
| `service` | Ingestion, process, quality, compliance, predictions, twin |
| `security` | JWT, device identity, rate limiting |
| `web` | Controllers and DTOs |
| `websocket` | Authenticated telemetry sessions |
| `mqtt` | Broker subscription and message validation |
| `scheduler` | Device health, rollups, data retention |

## AI Engine Architecture

```mermaid
flowchart LR
  api[FastAPI routes] --> registry[ModelRegistry]
  registry --> pt[PyTorch water-quality model]
  registry --> sk[scikit-learn models]
  registry --> card[model_card.json]
  api --> predictor[Predictor]
  predictor --> explanations[Feature attributions]
  api --> schemas[Pydantic contracts]
```

The AI engine does not access PostgreSQL. The backend sends the feature vector, receives an advisory response, persists it as a prediction record, and exposes review status.

## Data Flows

### Telemetry

1. Device posts one reading or a batch to `/api/ingest/*`, or publishes MQTT telemetry.
2. Backend validates device credentials and sensor ownership.
3. Ingestion validates timestamp, range, duplicate, quality flag, and rate behavior.
4. The reading is stored with source and `synthetic` label.
5. WebSocket subscribers receive the new reading.
6. Out-of-range values can raise alerts.
7. Rollup scheduler builds hourly history.
8. Retention scheduler removes readings older than the configured window.

### Prediction

1. User opens the prediction page and supplies process features.
2. Frontend posts to the backend prediction endpoint.
3. Backend calls `AiClient` with the canonical feature contract.
4. AI engine loads or trains model artifacts and returns predictions, explanations, and disclaimer.
5. Backend persists the advisory prediction and returns it.
6. A reviewer records notes and approval state.

### Compliance

1. Active rules define parameter thresholds.
2. Samples are recorded with stage, time, sampler, and type.
3. Results are associated with a rule and evaluated as within limit or exceeded.
4. Report generation summarizes results and rules for a period.
5. Submit and review transitions are audited.

## Data Model

```mermaid
erDiagram
  TREATMENT_PLANT ||--o{ TREATMENT_STAGE : contains
  TREATMENT_STAGE ||--o{ PROCESS_UNIT : contains
  PROCESS_UNIT ||--o{ SENSOR : hosts
  TREATMENT_PLANT ||--o{ SENSOR : owns
  DEVICE ||--o{ SENSOR : publishes
  SENSOR ||--o{ SENSOR_READING : produces
  SENSOR ||--o{ SENSOR_HOURLY : rolls_up
  TREATMENT_PLANT ||--o{ PROCESS_RECORD : records
  TREATMENT_PLANT ||--o{ EQUIPMENT : owns
  EQUIPMENT ||--o{ MAINTENANCE_ORDER : requires
  TREATMENT_PLANT ||--o{ ENVIRONMENTAL_INCIDENT : logs
  TREATMENT_PLANT ||--o{ COMPLIANCE_RULE : configures
  WATER_SAMPLE ||--o{ SAMPLE_RESULT : contains
  TREATMENT_PLANT ||--o{ WATER_SAMPLE : collects
  COMPLIANCE_RULE ||--o{ SAMPLE_RESULT : evaluates
  TREATMENT_PLANT ||--o{ COMPLIANCE_REPORT : generates
  TREATMENT_PLANT ||--o{ PREDICTION : stores
  TREATMENT_PLANT ||--o{ ALERT : raises
  DEVICE ||--o{ DEVICE_EVENT : emits
  APP_USER ||--o{ AUDIT_LOG : writes
```

The canonical migration is `backend/src/main/resources/db/migration/V1__schema.sql`. The unique reading constraint is `(sensor_id, recorded_at)`. Device secrets are hashed.

## Deployment Topology

```mermaid
flowchart TB
  browser[Browser] --> nginx[Nginx frontend]
  nginx -->|/api and /ws| backend[Backend pods]
  backend --> pg[(PostgreSQL)]
  backend --> ai[AI engine]
  backend --> mq[(Mosquitto)]
  simulator[Simulator pod] --> backend
  simulator --> mq
```

Docker Compose runs one container per service. Kubernetes runs two backend and two frontend replicas, one AI engine, one PostgreSQL, one Redis, and one Mosquitto in the supplied manifest.

## Architectural Decisions

| Decision | Rationale |
| --- | --- |
| Flyway with Hibernate validate | Reviewable schema and no silent drift |
| Stateless JWT API | Simple scaling and no session store |
| Separate device credentials | Machine identity should not reuse human roles |
| Dedicated Python AI service | Independent runtime and model lifecycle |
| REST plus WebSocket | CRUD clarity plus live telemetry |
| Schematic 3D scene | Avoids false fidelity claims |
| Synthetic demo data | Safe and reproducible evaluation |
| Canonical schema in backend resources | Builds, tests, and containers share one migration |

## Failure and Degradation

| Failure | Behavior |
| --- | --- |
| AI engine unavailable | Prediction endpoints return 503; other operations continue |
| MQTT unavailable | HTTP ingestion remains available; MQTT health disabled by default |
| WebSocket disconnect | Frontend retries every five seconds |
| Duplicate sensor timestamp | Reading rejected |
| Sensor not assigned to device | Reading rejected |
| Rate limit exceeded | Request rejected |
| Docker daemon unavailable | Local JVM, Python, and Node verification still possible |

## Scalability Constraints

- In-process rate limiting is not global across replicas.
- Redis is provisioned but not yet used by backend behavior.
- Scheduler leadership is not implemented.
- Model artifacts are local files, not a governed model registry.
- WebSocket fan-out is per application instance.
- Multi-plant support exists in the schema, but the demo UX targets one seeded plant.
