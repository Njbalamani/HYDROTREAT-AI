<div align="center">

<img src="assets/branding/logo.svg" alt="HYDROTREAT AI logo" width="96" />

# HYDROTREAT AI

### Water reclamation intelligence, engineered as a complete software system.

Operations telemetry, a 3D facility twin, transparent advisory AI, environmental workflows, and a production-shaped deployment stack.

**Synthetic demonstrator · Human-in-the-loop · Built for engineering review**

[Documentation](docs/README.md) · [Architecture](docs/ARCHITECTURE_DIAGRAMS.md) · [API](docs/API_DOCUMENTATION.md) · [Limitations](docs/LIMITATIONS.md)

</div>

<img src="assets/branding/hero-banner.svg" alt="Original HYDROTREAT AI aquatic facility artwork" width="100%" />

> Original project artwork. The facility visual is illustrative, not a photograph or validated plant model.

## What HYDROTREAT AI Is

A full-stack demonstration of how a water reclamation facility can unify:

- authenticated HTTP and MQTT sensor ingestion;
- live telemetry and hourly rollups;
- treatment-stage and process-performance monitoring;
- equipment condition, maintenance, and incident workflows;
- configurable water-quality limits and reviewable reports;
- a schematic 3D digital twin;
- advisory AI predictions with explanations and human review;
- Compose and Kubernetes deployment foundations.

The application is deliberately honest about its boundaries. All facility data is synthetic. AI metrics measure fit to a synthetic generator. Compliance rules are illustrative. The platform never commands plant equipment.

<table>
<tr>
<td width="50%">

### Implemented

- Java 21 / Spring Boot operations API
- JWT users and hashed device credentials
- HTTP single/batch and MQTT telemetry
- WebSocket live updates
- PostgreSQL schema with Flyway
- Redis service in the deployment stack
- FastAPI AI engine with five advisory model paths
- React + TypeScript + Three.js console
- Compose, Nginx, and Kubernetes manifests
- Audit, retention, offline-device, and rollup schedulers

</td>
<td width="50%">

### Explicitly Not Implemented

- Real plant or laboratory data
- Automatic process control
- CFD, hydraulic, or reaction simulation
- Certified regulatory compliance
- Reverse osmosis or membrane modeling
- SCADA, PLC, LIMS, CMMS, or historian integration
- Field-validated AI accuracy claims
- Production SSO, MFA, or SIEM integration

</td>
</tr>
</table>

## System Architecture

```mermaid
flowchart LR
  BROWSER[React operations console] -->|REST and WebSocket| API[Spring Boot API]
  SIM[Synthetic telemetry simulator] -->|HTTP or MQTT| API
  API --> DB[(PostgreSQL 16)]
  API --> REDIS[(Redis 7)]
  API --> MQTT[Mosquitto 2]
  API --> AI[FastAPI AI engine]
  AI --> MODELS[(PyTorch and scikit-learn artifacts)]
```

| Layer | Technology | Responsibility |
| --- | --- | --- |
| Console | React 18, TypeScript 5.7, Vite 6, Three.js, React Three Fiber, Drei, Framer Motion, GSAP | Dashboards, telemetry, twin, workflows |
| API | Java 21, Spring Boot 3.4, Security, JPA, Flyway, WebSocket, Paho MQTT | Identity, ingestion, calculations, persistence |
| AI | Python 3.12, FastAPI, PyTorch CPU, scikit-learn, pandas, numpy | Five advisory prediction paths |
| Data | PostgreSQL 16, Redis 7 | Relational source of truth, cache service |
| Messaging | Mosquitto 2 | Optional device telemetry transport |
| Delivery | Docker Compose, Nginx, Kubernetes | Local stack and deployment starting point |

## Console Experience

<img src="assets/images/control-room.svg" alt="Original conceptual HYDROTREAT AI operations control room illustration" width="100%" />

> Original concept illustration for the project. It is not a product screenshot.

Routes:

| Route | Purpose |
| --- | --- |
| `/login` | JWT authentication |
| `/` | Operations dashboard and aggregate performance |
| `/twin` | Interactive schematic 3D facility |
| `/sensors` | Telemetry explorer and charts |
| `/predictions` | Advisory AI requests, history, explanations, review |
| `/equipment` | Assets, condition, failure risk, maintenance |
| `/sludge` | Production, processing, and disposal records |
| `/compliance` | Rules, samples, results, reports, approvals |
| `/incidents` | Environmental and operational incidents |
| `/audit` | Admin-only audit trail |

<div align="center">
<img src="assets/screenshots/login-console.png" alt="Actual HYDROTREAT AI login console screenshot" width="88%" />
<br />
<sub>Actual login screen captured from the running frontend. No dashboard screenshot is claimed because the full stack was not running.</sub>
</div>

## Repository Map

```text
HydroTreat-AI/
├── backend/                  Spring Boot API, tests, Flyway migration, Dockerfile
├── ai-engine/                FastAPI service, training code, tests, model artifacts
├── frontend/                 React console, 3D twin, Nginx config, Dockerfile
├── integrations/simulator/   Synthetic HTTP/MQTT telemetry generator
├── database/                 Database overview
├── data/                     Example synthetic telemetry
├── assets/                   Original branding, concept art, login screenshot
├── infra/k8s/                Kubernetes manifest
├── scripts/                  Smoke test and operations helpers
├── tests/                    Cross-module verification runner
├── docs/                     Complete engineering documentation
├── docker-compose.yml        Local multi-service stack
└── .env.example              Configuration template
```

## Quick Start

### Docker Compose

Prerequisite: Docker Desktop with the Linux engine running.

```powershell
Set-Location .\HydroTreat-AI
Copy-Item .env.example .env
docker compose up --build -d
docker compose --profile simulator up -d simulator
```

Open `http://localhost:3000`.

Health endpoints:

- Backend: `http://localhost:8080/actuator/health`
- AI engine: `http://localhost:8000/health`

> Compose configuration parsing passed in the authoring environment. Image builds and live container startup were not verified because the Docker daemon was unavailable. See [TESTING.md](docs/TESTING.md).

### Demo Accounts

| Username | Role |
| --- | --- |
| `admin` | ADMIN |
| `engineer` | ENGINEER |
| `operator` | OPERATOR |
| `viewer` | VIEWER |

Password: `HydroDemo!2026`

Seeded plant: `RWP-01`, Riverside Water Reclamation Facility. Jurisdiction: `DEMO-JURISDICTION (illustrative, non-legal)`.

### Native Development

Backend, with PostgreSQL running and environment values configured:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
& 'C:\Users\bmani\AppData\Local\Temp\opencode\maven\apache-maven-3.9.9\bin\mvn.cmd' -f backend\pom.xml spring-boot:run
```

AI engine:

```powershell
Set-Location ai-engine
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000
```

Frontend:

```powershell
Set-Location frontend
npm install
npm run dev
```

Telemetry simulator:

```powershell
python integrations\simulator\simulate.py --backend http://localhost:8080 --interval 15
```

Optional MQTT publication:

```powershell
python integrations\simulator\simulate.py --mqtt --mqtt-host localhost --interval 15
```

## Telemetry Contracts

| Path | Contract |
| --- | --- |
| HTTP single | `POST /api/ingest/readings` |
| HTTP batch | `POST /api/ingest/batch`, maximum 100 readings |
| Device headers | `X-Device-Key`, `X-Device-Secret` |
| MQTT | `hydrotreat/{plantCode}/{deviceKey}/telemetry` |
| Live stream | `/ws/telemetry?token=<JWT>` |

Seeded devices:

| Device | Key |
| --- | --- |
| `SIM-01` | `htk_simulator01` |
| `EDGE-02` | `htk_edge02` |

Demo secrets are in the [sensor integration guide](docs/SENSOR_AND_IOT_INTEGRATION.md). Never reuse them outside the demo.

## Advisory AI

```mermaid
flowchart LR
  REQ[Backend prediction request] --> API[FastAPI]
  API --> REG[Model registry]
  REG --> WQ[Water quality MLP]
  REG --> PERF[Performance model]
  REG --> ANOM[Anomaly model]
  REG --> RISK[Discharge-risk model]
  REG --> TREND[Trend model]
  WQ --> RES[Prediction, confidence, explanation, disclaimer]
  PERF --> RES
  ANOM --> RES
  RISK --> RES
  TREND --> RES
  RES --> REVIEW[Stored for human review]
```

| Prediction | Output |
| --- | --- |
| `water-quality` | Effluent COD, BOD, TSS, NH4-N, pH |
| `performance` | Removal percentages and composite index |
| `anomaly` | Score and deviating features |
| `discharge-risk` | Advisory probability and risk band |
| `trend` | Future COD estimate |

Synthetic holdout results:

| Metric | Value |
| --- | --- |
| COD MAE | 4.0991 mg/L |
| BOD MAE | 1.9936 mg/L |
| TSS MAE | 2.4206 mg/L |
| NH4-N MAE | 0.6866 mg/L |
| pH MAE | 0.0967 |
| Anomaly p95 / p99 | 0.53193 / 0.58118 |
| Discharge-risk ROC AUC | 0.9815 |
| Trend COD MAE | 4.9114 mg/L |

These are synthetic-generator metrics, not field accuracy claims.

## Verification

```powershell
& .\tests\run-all.ps1
```

| Check | Result |
| --- | --- |
| Backend test suite | 10 passed |
| AI test suite | 4 passed |
| Frontend production build | Passed |
| Compose configuration parse | Passed |
| Kubernetes YAML parse | Passed |
| Mermaid diagrams | 39 rendered successfully |
| Local documentation links | Validated |
| Docker image build and live stack | Blocked: Docker daemon unavailable |

The runner verifies backend tests, AI tests, simulator syntax, frontend production build, and Compose configuration.

## Engineering Boundaries

- Synthetic data is labeled.
- Predictions are advisory and require review.
- No automatic equipment control exists.
- Compliance rules and reports are demonstrators, not certifications.
- The 3D twin is schematic, not CFD or hydraulic simulation.
- No real environmental threshold is asserted.
- No claim of field validation or production readiness is made.

Read [LIMITATIONS.md](docs/LIMITATIONS.md) before evaluating the project.

## Documentation

| Start | Deep dive |
| --- | --- |
| [Project overview](docs/PROJECT_OVERVIEW.md) | [System architecture](docs/SYSTEM_ARCHITECTURE.md) |
| [Technical architecture](docs/TECHNICAL_ARCHITECTURE.md) | [Architecture diagrams](docs/ARCHITECTURE_DIAGRAMS.md) |
| [API documentation](docs/API_DOCUMENTATION.md) | [Database design](docs/DATABASE_DESIGN.md) |
| [AI/ML architecture](docs/AI_ML_ARCHITECTURE.md) | [Water treatment system](docs/WATER_TREATMENT_SYSTEM.md) |
| [Water quality analysis](docs/WATER_QUALITY_ANALYSIS.md) | [Purification workflows](docs/PURIFICATION_WORKFLOWS.md) |
| [Process monitoring](docs/PROCESS_MONITORING.md) | [Environmental monitoring](docs/ENVIRONMENTAL_MONITORING.md) |
| [Data processing](docs/DATA_PROCESSING.md) | [Sensor and IoT integration](docs/SENSOR_AND_IOT_INTEGRATION.md) |
| [Digital twin](docs/DIGITAL_TWIN.md) | [Security and privacy](docs/SECURITY_AND_PRIVACY.md) |
| [Deployment](docs/DEPLOYMENT.md) | [Testing](docs/TESTING.md) |
| [Troubleshooting](docs/TROUBLESHOOTING.md) | [Limitations](docs/LIMITATIONS.md) |

## Project Identity

**Author:** N J Bala Manikantan  
**License:** MIT, copyright 2026 N J Bala Manikantan  
**Repository:** [github.com/Njbalamani/HYDROTREAT-AI](https://github.com/Njbalamani/HYDROTREAT-AI)

<div align="center">

**Clear water. Clear evidence. Clear boundaries.**

</div>
