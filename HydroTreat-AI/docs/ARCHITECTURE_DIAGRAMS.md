# Architecture Diagrams

This page collects the primary diagrams. Unless a section is explicitly labeled conceptual or planned, the element exists in this repository.

## System Context

```mermaid
flowchart LR
  USER[Operations, engineering, and admin users] --> WEB[React web console]
  WEB --> API[Spring Boot backend]
  SIM[Synthetic telemetry simulator] --> API
  API --> DB[(PostgreSQL)]
  API --> CACHE[(Redis)]
  API --> MQTT[Mosquitto broker]
  API --> AI[FastAPI AI engine]
  AI --> ART[(Model artifacts)]
```

## Implemented Container View

```mermaid
flowchart TB
  subgraph Client
    FE[Frontend: React, TypeScript, Vite, Three.js]
  end
  subgraph Application
    BE[Backend: Java 21, Spring Boot]
    AI[AI engine: Python 3.12, FastAPI, PyTorch]
  end
  subgraph Data
    PG[(PostgreSQL 16)]
    RD[(Redis 7)]
    MV[(Model artifact volume)]
  end
  subgraph Messaging
    MQ[Mosquitto 2]
    WS[WebSocket endpoint]
  end
  subgraph EdgeDemo
    SIM[Telemetry simulator]
  end
  FE -->|REST and WebSocket| BE
  SIM -->|HTTP or MQTT| BE
  SIM -->|MQTT| MQ
  MQ --> BE
  BE -->|JDBC and Flyway| PG
  BE -->|Cache| RD
  BE -->|HTTP JSON| AI
  AI --> MV
  BE --> WS
  WS --> FE
```

## Request and Data Flow

```mermaid
sequenceDiagram
  participant Sim as Simulator
  participant API as Backend
  participant DB as PostgreSQL
  participant AI as AI Engine
  participant UI as Frontend
  Sim->>API: Authenticated telemetry
  API->>API: Validate sensor ownership and range
  API->>DB: Store reading and alerts
  API-->>UI: WebSocket reading update
  UI->>API: Dashboard and history requests
  API->>DB: Query aggregates and records
  API-->>UI: JSON response
  UI->>API: Request advisory prediction
  API->>AI: Canonical feature vector
  AI-->>API: Prediction and explanation
  API->>DB: Store prediction for review
  API-->>UI: Prediction with disclaimer
```

## Telemetry Ingestion

```mermaid
flowchart TB
  A[HTTP single] --> V[Device authentication]
  B[HTTP batch] --> V
  C[MQTT topic] --> V
  V --> D{Sensor assigned to device}
  D -- no --> X[Reject]
  D -- yes --> E{Duplicate timestamp}
  E -- yes --> Y[Conflict]
  E -- no --> F{Inside valid range}
  F -- yes --> G[Store GOOD or supplied flag]
  F -- no --> H[Store and raise alert]
  G --> I[Publish WebSocket]
  H --> I
  G --> J[Update device last seen]
  H --> J
```

## AI Inference

```mermaid
flowchart LR
  REQ[Prediction request] --> V[Validate and normalize features]
  V --> R[Model registry]
  R --> W[Water quality MLP]
  R --> P[Performance model]
  R --> S[Anomaly model]
  R --> D[Discharge-risk model]
  R --> T[Trend model]
  W --> O[Outputs]
  P --> O
  S --> O
  D --> O
  T --> O
  O --> X[Explanations and disclaimer]
  X --> RES[Response]
```

## Data Model

```mermaid
erDiagram
  TREATMENT_PLANT ||--o{ PROCESS_STAGE : contains
  TREATMENT_PLANT ||--o{ PROCESS_UNIT : contains
  TREATMENT_PLANT ||--o{ DEVICE : registers
  TREATMENT_PLANT ||--o{ COMPLIANCE_RULE : configures
  TREATMENT_PLANT ||--o{ COMPLIANCE_REPORT : produces
  PROCESS_STAGE ||--o{ PROCESS_UNIT : groups
  PROCESS_STAGE ||--o{ PROCESS_RECORD : records
  PROCESS_UNIT ||--o{ SENSOR : hosts
  PROCESS_UNIT ||--o{ EQUIPMENT : contains
  DEVICE ||--o{ SENSOR : owns
  DEVICE ||--o{ DEVICE_EVENT : emits
  SENSOR ||--o{ SENSOR_READING : measures
  SENSOR ||--o{ HOURLY_ROLLUP : aggregates
  SENSOR ||--o{ WATER_SAMPLE : supports
  EQUIPMENT ||--o{ MAINTENANCE_ORDER : receives
  TREATMENT_PLANT ||--o{ PREDICTION : stores
  TREATMENT_PLANT ||--o{ ALERT : raises
  TREATMENT_PLANT ||--o{ INCIDENT : records
  TREATMENT_PLANT ||--o{ SLUDGE_RECORD : tracks
  WATER_SAMPLE ||--o{ SAMPLE_RESULT : contains
  COMPLIANCE_RULE ||--o{ SAMPLE_RESULT : evaluates
  USER_ACCOUNT ||--o{ AUDIT_EVENT : performs
```

Additional implemented entities include users, roles, refresh tokens, report review data, alert acknowledgement, and prediction review fields.

## Deployment Topology

```mermaid
flowchart TB
  BROWSER[Browser] --> NGINX[Nginx or frontend service]
  NGINX --> BE[Backend pods]
  BE --> PG[(PostgreSQL)]
  BE --> RD[(Redis)]
  BE --> AI[AI engine]
  BE --> MQ[Mosquitto]
  SIM[Simulator] --> BE
  SIM --> MQ
```

This topology is represented by `docker-compose.yml` and `infra/k8s/hydrotreat.yaml`. Compose parsing and YAML parsing passed. Container startup and cluster deployment were not verified because Docker was unavailable.

## Security Boundaries

```mermaid
flowchart LR
  U[User session] -->|JWT| API[Backend API]
  D[Device] -->|Key and secret| ING[Ingestion API]
  API -->|Role check| PRIV[Privileged operations]
  API -->|Prepared queries| DB[(Database)]
  API -->|Service URL| AI[AI service]
  API -->|Audit| LOG[(Audit event)]
```

## Digital Twin

```mermaid
flowchart LR
  DATA[Plant, stage, unit, sensor, link metadata] --> TWIN[Twin API]
  TWIN --> R3F[React Three Fiber scene]
  R3F --> CAM[Camera anchors]
  R3F --> TANK[Stage units]
  R3F --> STATUS[Sensor and flow status]
```

The twin is a data-driven 3D visualization. It is not a CFD, hydraulic, biological, or structural simulation.

## Conceptual Future Edge Architecture

```mermaid
flowchart LR
  PLC[PLC or SCADA] -.->|planned| EDGE[Edge collector]
  SENSOR[Field sensors] -.->|planned| EDGE
  EDGE -.->|buffered MQTT/TLS| BROKER[Broker]
  BROKER -.-> CLOUD[Platform]
```

This edge collector, industrial protocol adapter, store-and-forward buffer, and hardware integration are planned concepts only. They are not implemented.

## Conceptual Membrane and RO Extension

```mermaid
flowchart LR
  FILT[Implemented tertiary filtration] -.->|planned| MF[Ultrafiltration]
  MF -.->|planned| RO[Reverse osmosis]
  RO -.->|planned| REMIN[Remineralization]
```

No membrane, RO, flux, recovery, fouling, or cleaning logic exists in the current codebase.
