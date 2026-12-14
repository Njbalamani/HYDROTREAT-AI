# Limitations and Validation Statement

HYDROTREAT AI is a software engineering demonstrator. It is not a certified environmental compliance system, process-control system, safety instrumented system, or validated digital twin.

## Data

- All included plant data is deterministic demo data.
- Simulated readings are marked `synthetic: true`.
- No customer, utility, or real facility data is included.
- No laboratory cross-validation or field calibration has been performed.
- The compliance jurisdiction is explicitly labeled `DEMO-JURISDICTION (illustrative, non-legal)`.

## AI

- Models are trained on synthetic data generated from engineering-inspired relationships.
- Holdout metrics measure fit to the generator, not real-world accuracy.
- Predictions are advisory and require qualified human review.
- There is no automatic control of aeration, pumps, valves, chemical dosing, or discharge.
- There is no production drift detection, shadow deployment, champion-challenger process, or retraining schedule.
- Explanations are descriptive attributions, not causal proof.

## Digital Twin

- Geometry is schematic and derived from demo layout metadata.
- No CFD, hydraulic, structural, thermal, or reaction simulation is performed.
- The scene is not suitable for construction, safety planning, or regulatory reporting.

## Compliance

- Rules and reports are configurable demonstrations.
- Report approval is a workflow, not a legal certification.
- Exceedance calculations depend on the configured demo rules and available sample results.
- Real deployment requires jurisdiction-specific legal review, method validation, chain of custody, and records retention controls.

## Operations

- Maintenance and incident workflows are demonstration implementations.
- No CMMS, ERP, LIMS, SCADA, historian, or GIS integration is included.
- Redis is provisioned but not yet integrated into backend behavior.
- Backend schedulers are in-process and not safe for uncoordinated multi-replica execution.
- Rate limiting is in-process and not globally enforced across replicas.

## Security and Reliability

- Demo secrets, open MQTT access, and HTTP Compose endpoints are development defaults.
- No penetration test, formal threat model approval, disaster-recovery exercise, or production load test has been completed.
- Kubernetes manifests are deployment starting points, not a production hardening guarantee.
- No service-level objective, high-availability validation, or chaos testing has been performed.
- Docker image builds and the full Compose stack were not verified because the Docker daemon was unavailable in the build environment. Compose configuration parsing did pass.

## Appropriate Use

Appropriate:

- Software architecture demonstration.
- API, UI, and workflow prototyping.
- Synthetic-data model pipeline evaluation.
- Engineering discussion about integration boundaries.

Not appropriate:

- Regulatory compliance attestation.
- Real discharge decisions.
- Automatic process control.
- Safety-critical operation.
- Claims of field-validated AI accuracy.
- Construction or equipment design.
