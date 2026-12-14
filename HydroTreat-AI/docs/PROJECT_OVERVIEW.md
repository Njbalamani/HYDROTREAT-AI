# Project Overview

## Vision

HYDROTREAT AI is a premium engineering demonstrator for intelligent water treatment operations. It unifies water quality telemetry, treatment process monitoring, environmental workflows, advisory machine learning, and a 3D facility view in one maintainable platform.

The vision is a clear control-room experience where operators can see the treatment train, engineers can inspect measurement quality, and analysts can review model output without confusing prediction with certified measurement or legal compliance.

## Problem Statement

Water treatment teams work across disconnected systems:

- sensors and gateways publish measurements in different formats;
- laboratory results and permit-style limits live in separate records;
- equipment condition and maintenance status are not linked to process performance;
- historical trends are difficult to compare with current operations;
- machine-learning prototypes rarely include validation, explanation, or human review;
- digital-twin demonstrations often overstate physical fidelity.

HYDROTREAT AI addresses the software integration problem with a coherent, auditable, and honest reference implementation. It does not replace a validated plant process model.

## Objectives

1. Provide a complete full-stack reference for wastewater treatment intelligence.
2. Preserve measurement units, timestamps, source, and synthetic/measured distinctions.
3. Demonstrate secure user and device authentication.
4. Provide live telemetry through HTTP, MQTT, and WebSocket.
5. Calculate treatment performance with transparent formulas.
6. Provide advisory AI predictions with explanations and disclaimers.
7. Model compliance workflows without inventing legal standards.
8. Provide a schematic digital twin based on real database metadata.
9. Document deployment, testing, limitations, and maintenance.
10. Keep the project safe to run with synthetic data.

## Implemented Scope

| Area | Status | Evidence |
| --- | --- | --- |
| Authentication and roles | Implemented | JWT login, RBAC annotations, seeded users |
| Plant and stage model | Implemented | `treatment_plant`, `treatment_stage`, `process_unit` |
| Sensor telemetry | Implemented | HTTP batch ingest, MQTT ingest, WebSocket push |
| Water quality calculations | Implemented | Removal percentage, limit evaluation, performance index |
| Digital twin | Implemented | R3F scene, generated GLB, database layout metadata |
| Dashboard | Implemented | Plant summary, KPIs, alerts, predictions |
| Predictions | Implemented | Five advisory prediction types and review workflow |
| Equipment and maintenance | Implemented | Assets, condition, runtime, work orders |
| Sludge records | Implemented | Production, processing, transport, disposal records |
| Compliance workflow | Implemented | Rules, samples, results, reports, submit/review |
| Incidents | Implemented | Environmental incident lifecycle |
| Alerts | Implemented | Range, risk, and workflow alerts with acknowledgement |
| Audit | Implemented | Authenticated action trail, admin view |
| Model training | Implemented | Deterministic synthetic training and artifacts |
| Deployment | Implemented | Dockerfiles, Compose, Nginx, Kubernetes manifests |
| Automated tests | Implemented | Backend, AI, build, configuration checks |

## Water Treatment Scope

The seeded treatment train contains:

1. Inlet and screening
2. Primary treatment
3. Biological treatment
4. Aeration
5. Secondary clarification
6. Tertiary filtration
7. UV disinfection
8. Sludge processing

The platform models stage metadata, process records, measurements, performance calculations, and alerts. It does not simulate hydraulics, reaction kinetics, membrane transport, filtration breakthrough, or UV dose physics.

## AI Scope

Implemented advisory workflows:

- Effluent water-quality prediction
- Process performance prediction
- Anomaly scoring
- Discharge-risk classification
- Short COD trend prediction

The models train on a deterministic synthetic process generator. Holdout metrics describe fit to that generator, not field accuracy.

## Environmental Scope

Environmental records include incidents, sludge handling, sample results, configured limits, and compliance reports. The included jurisdiction is explicitly illustrative:

`DEMO-JURISDICTION (illustrative, non-legal)`

No drinking-water certification, permit compliance, laboratory accreditation, or regulatory submission is claimed.

## Out of Scope

- Automatic valve, pump, blower, or chemical-dosing control
- CFD, hydraulic, structural, or membrane simulation
- Real SCADA, LIMS, CMMS, ERP, or GIS integration
- Real customer or regulated environmental data
- Certified environmental reporting
- Field-validated predictive maintenance

## Success Criteria

The project is successful when a new developer can:

1. install dependencies;
2. launch the stack;
3. authenticate;
4. inspect the treatment train and telemetry;
5. run the tests;
6. understand the AI inputs and limitations;
7. trace a measurement from ingestion to storage, alerting, and display;
8. deploy with a clear list of required production changes.
