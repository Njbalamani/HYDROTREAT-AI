<div align="center">

<img src="HydroTreat-AI/assets/branding/logo.svg" alt="HYDROTREAT AI logo" width="104" />

# HYDROTREAT AI

### An end-to-end water reclamation intelligence demonstrator.

Telemetry · Digital twin · Advisory AI · Environmental workflows · Deployment engineering

**Synthetic data · Human-in-the-loop · Engineering-honest**

[Enter the project](HydroTreat-AI/README.md) · [Architecture](HydroTreat-AI/docs/ARCHITECTURE_DIAGRAMS.md) · [Documentation](HydroTreat-AI/docs/README.md) · [Limitations](HydroTreat-AI/docs/LIMITATIONS.md)

</div>

<img src="HydroTreat-AI/assets/branding/hero-banner.svg" alt="Original HYDROTREAT AI water facility artwork" width="100%" />

> Original aquatic facility artwork created for this repository. Illustrative only.

## The Project

HYDROTREAT AI explores a practical question:

> **What would it take to connect water treatment telemetry, process understanding, advisory machine learning, environmental workflows, and a spatial operations view into one reviewable software system?**

This repository is the answer as a working engineering demonstrator, not a product claim. It combines a Spring Boot operations API, a FastAPI/PyTorch prediction engine, a React and Three.js console, MQTT/HTTP ingestion, PostgreSQL, Redis, Compose, Nginx, and Kubernetes manifests.

Everything is organized under [`HydroTreat-AI/`](HydroTreat-AI/). This root README is the repository landing page.

<table>
<tr>
<td width="33%" valign="top">

### Monitor

- Live sensor telemetry
- WebSocket updates
- Hourly rollups
- Range alerts
- Device health

</td>
<td width="33%" valign="top">

### Understand

- Removal efficiency
- Performance index
- Equipment risk
- Compliance limits
- Incident and sludge records

</td>
<td width="33%" valign="top">

### Predict

- Water-quality outputs
- Anomaly scores
- Discharge-risk probability
- Performance forecasts
- Trend estimates

</td>
</tr>
</table>

## Product Surface

<img src="HydroTreat-AI/assets/images/control-room.svg" alt="Original conceptual HYDROTREAT AI control room illustration" width="100%" />

> Original concept illustration. Not a software screenshot.

| Area | What is implemented |
| --- | --- |
| Operations console | Dashboard, sensor explorer, history charts, alerts |
| Digital twin | Schematic 3D treatment train with camera anchors and live beacons |
| AI workspace | Five prediction paths, explanations, confidence, review state |
| Asset operations | Equipment condition, failure-risk heuristic, maintenance orders |
| Environmental workflow | Samples, results, demo limits, reports, approvals, incidents |
| Ingestion | Authenticated single/batch HTTP and MQTT telemetry |
| Security | JWT users, role-based access, hashed device secrets, audit trail |
| Delivery | Docker Compose, Nginx, Kubernetes starting manifest |

The actual login screen was captured from the running frontend:

<img src="HydroTreat-AI/assets/screenshots/login-console.png" alt="HYDROTREAT AI login console screenshot" width="100%" />

## Architecture at a Glance

```mermaid
flowchart LR
  UI[React + Three.js console] -->|REST / WebSocket| BE[Spring Boot backend]
  SIM[Synthetic simulator] -->|HTTP / MQTT| BE
  BE --> PG[(PostgreSQL)]
  BE --> RD[(Redis)]
  BE --> MQ[Mosquitto]
  BE --> AI[FastAPI AI engine]
  AI --> MODELS[(Model artifacts)]
```

```mermaid
flowchart LR
  INLET[Inlet] --> PRIMARY[Primary]
  PRIMARY --> BIO[Biological]
  BIO --> AER[Aeration]
  AER --> CLAR[Secondary clarifier]
  CLAR --> FILT[Filtration]
  FILT --> UV[UV disinfection]
  CLAR --> SLUDGE[Sludge processing]
```

## Quick Start

```powershell
Set-Location .\HydroTreat-AI
Copy-Item .env.example .env
docker compose up --build -d
docker compose --profile simulator up -d simulator
```

Open `http://localhost:3000`. Sign in with `engineer` / `HydroDemo!2026`.

Full setup, native development commands, API contracts, and operational notes are in the [project handbook](HydroTreat-AI/README.md).

## Verification Status

| Check | Status |
| --- | --- |
| Backend suite | 10 tests passed |
| AI suite | 4 tests passed |
| Frontend production build | Passed |
| Compose configuration | Parsed successfully |
| Kubernetes YAML | Parsed successfully |
| Live Docker stack | Not verified; Docker daemon unavailable |

No image-build or runtime success is claimed for Docker in this environment.

## Engineering Honesty

This project intentionally draws hard boundaries:

- All included plant and sensor data is synthetic.
- AI results measure fit to a synthetic generator, not field accuracy.
- Compliance rules are labeled illustrative and non-legal.
- Reports are approval workflows, not certifications.
- The 3D twin is a schematic visualization, not CFD or process simulation.
- Nothing controls plant equipment automatically.
- No real SCADA, PLC, LIMS, CMMS, or historian integration exists.

See the complete [limitations and validation statement](HydroTreat-AI/docs/LIMITATIONS.md).

## Explore the Engineering

| Foundation | Domain | Operations |
| --- | --- | --- |
| [Project overview](HydroTreat-AI/docs/PROJECT_OVERVIEW.md) | [Water treatment system](HydroTreat-AI/docs/WATER_TREATMENT_SYSTEM.md) | [Security and privacy](HydroTreat-AI/docs/SECURITY_AND_PRIVACY.md) |
| [System architecture](HydroTreat-AI/docs/SYSTEM_ARCHITECTURE.md) | [Water quality analysis](HydroTreat-AI/docs/WATER_QUALITY_ANALYSIS.md) | [Deployment](HydroTreat-AI/docs/DEPLOYMENT.md) |
| [Technical architecture](HydroTreat-AI/docs/TECHNICAL_ARCHITECTURE.md) | [Purification workflows](HydroTreat-AI/docs/PURIFICATION_WORKFLOWS.md) | [Testing](HydroTreat-AI/docs/TESTING.md) |
| [Architecture diagrams](HydroTreat-AI/docs/ARCHITECTURE_DIAGRAMS.md) | [Process monitoring](HydroTreat-AI/docs/PROCESS_MONITORING.md) | [Troubleshooting](HydroTreat-AI/docs/TROUBLESHOOTING.md) |
| [Database design](HydroTreat-AI/docs/DATABASE_DESIGN.md) | [Environmental monitoring](HydroTreat-AI/docs/ENVIRONMENTAL_MONITORING.md) | [AI/ML architecture](HydroTreat-AI/docs/AI_ML_ARCHITECTURE.md) |
| [API documentation](HydroTreat-AI/docs/API_DOCUMENTATION.md) | [Data processing](HydroTreat-AI/docs/DATA_PROCESSING.md) | [Sensor and IoT](HydroTreat-AI/docs/SENSOR_AND_IOT_INTEGRATION.md) |

## Author

**N J Bala Manikantan**

MIT License · Copyright (c) 2026 N J Bala Manikantan

<div align="center">

**HYDROTREAT AI**  
*Water intelligence with visible evidence and visible limits.*

</div>
