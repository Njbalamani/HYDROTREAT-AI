# HYDROTREAT AI Documentation

This directory is the technical documentation hub for the HYDROTREAT AI water treatment intelligence platform.

## Status Legend

| Label | Meaning |
| --- | --- |
| Implemented | Present in code and covered by a real workflow or API |
| Partially implemented | Data model or workflow exists, but production hardening or validation is incomplete |
| Conceptual | Proposed design only; not implemented |
| Not implemented | Explicitly outside the current scope |

## Start Here

| Document | Audience | Purpose |
| --- | --- | --- |
| [PROJECT_OVERVIEW.md](PROJECT_OVERVIEW.md) | Everyone | Vision, problem, scope, implemented capabilities |
| [SYSTEM_ARCHITECTURE.md](SYSTEM_ARCHITECTURE.md) | Architects | Components, boundaries, data flow |
| [TECHNICAL_ARCHITECTURE.md](TECHNICAL_ARCHITECTURE.md) | Engineers | Detailed frontend, backend, AI, database, deployment design |
| [ARCHITECTURE_DIAGRAMS.md](ARCHITECTURE_DIAGRAMS.md) | Architects and reviewers | Implemented and conceptual Mermaid diagrams |
| [DATABASE_DESIGN.md](DATABASE_DESIGN.md) | Backend and data engineers | Tables, relationships, constraints, migrations |
| [API_DOCUMENTATION.md](API_DOCUMENTATION.md) | Integrators | Endpoints, authentication, payloads, errors |

## Water Domain

| Document | Purpose |
| --- | --- |
| [WATER_TREATMENT_SYSTEM.md](WATER_TREATMENT_SYSTEM.md) | Treatment train, stage roles, actual implemented behavior |
| [WATER_QUALITY_ANALYSIS.md](WATER_QUALITY_ANALYSIS.md) | Parameters, units, calculations, quality flags, limitations |
| [PURIFICATION_WORKFLOWS.md](PURIFICATION_WORKFLOWS.md) | Screening through disinfection and sludge handling |
| [PROCESS_MONITORING.md](PROCESS_MONITORING.md) | Live monitoring, performance, alerts, rollups, reports |
| [ENVIRONMENTAL_MONITORING.md](ENVIRONMENTAL_MONITORING.md) | Incidents, sludge, discharge-risk logic, compliance boundaries |
| [DATA_PROCESSING.md](DATA_PROCESSING.md) | Ingestion, validation, storage, rollup, and retention pipelines |

## AI, IoT, and Twin

| Document | Purpose |
| --- | --- |
| [AI_ML_ARCHITECTURE.md](AI_ML_ARCHITECTURE.md) | Models, features, training, inference, metrics, limits |
| [SENSOR_AND_IOT_INTEGRATION.md](SENSOR_AND_IOT_INTEGRATION.md) | Device authentication, HTTP, MQTT, simulator |
| [DIGITAL_TWIN.md](DIGITAL_TWIN.md) | Three-dimensional facility view and coordinate model |

## Operations

| Document | Purpose |
| --- | --- |
| [SECURITY_AND_PRIVACY.md](SECURITY_AND_PRIVACY.md) | Identity, authorization, data integrity, hardening |
| [DEPLOYMENT.md](DEPLOYMENT.md) | Compose, Kubernetes, production requirements |
| [TESTING.md](TESTING.md) | Test structure, commands, actual results, gaps |
| [TROUBLESHOOTING.md](TROUBLESHOOTING.md) | Common installation and runtime failures |
| [LIMITATIONS.md](LIMITATIONS.md) | Explicit scientific, regulatory, and production boundaries |

## Reading Paths

New developer:

1. `PROJECT_OVERVIEW.md`
2. `SYSTEM_ARCHITECTURE.md`
3. `TECHNICAL_ARCHITECTURE.md`
4. Inner `README.md`
5. `TESTING.md`

Water domain reviewer:

1. `WATER_TREATMENT_SYSTEM.md`
2. `WATER_QUALITY_ANALYSIS.md`
3. `PROCESS_MONITORING.md`
4. `LIMITATIONS.md`

AI reviewer:

1. `AI_ML_ARCHITECTURE.md`
2. `DATA_PROCESSING.md`
3. `LIMITATIONS.md`

Deployment engineer:

1. `SECURITY_AND_PRIVACY.md`
2. `DEPLOYMENT.md`
3. `TROUBLESHOOTING.md`
