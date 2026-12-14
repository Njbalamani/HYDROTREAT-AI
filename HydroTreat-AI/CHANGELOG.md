# Changelog

All notable changes to HYDROTREAT AI are documented here.

## [1.0.0] - 2026-12-14

### Added

- Dedicated `HydroTreat-AI/` project folder inside the GitHub repository root.
- Premium landing README and technical developer handbook.
- Original SVG brand assets and an actual login-console screenshot.
- Spring Boot API for plants, sensors, telemetry, process records, equipment, maintenance, sludge, incidents, compliance, predictions, alerts, devices, and audit.
- FastAPI prediction service with water-quality, anomaly, performance, discharge-risk, and trend workflows.
- React and React Three Fiber operations console with dashboard, digital twin, sensors, predictions, equipment, sludge, compliance, incidents, and audit pages.
- MQTT and HTTP synthetic telemetry simulator.
- PostgreSQL schema managed by Flyway, with demo seeding and infrastructure services.
- Docker Compose stack, container images, Nginx reverse proxy, and Kubernetes manifests.
- Architecture, API, database, water treatment, water quality, monitoring, security, deployment, testing, troubleshooting, and limitations documentation.
- Cross-module validation scripts, telemetry sample data, and database design notes.

### Changed

- Moved the AI service directory to `ai-engine/`.
- Moved the simulator to `integrations/simulator/`.
- Updated Compose, Kubernetes, and verification script references after restructuring.

### Security

- Replaced usable example secret defaults with placeholders in `.env.example`.
- Documented demo credentials, open MQTT development configuration, and production hardening requirements.
- Preserved device-secret hashing, JWT authentication, authorization annotations, duplicate-reading rejection, range checks, and audit logging.

### Validation

- Backend test suite: 10 tests passed.
- AI service tests: 4 tests passed.
- Frontend production build: passed.
- Docker Compose configuration: valid.
- Kubernetes YAML: parsed successfully.

## [Unreleased]

- Add shared Redis-backed rate limiting and scheduler leadership.
- Add browser-level end-to-end tests.
- Add model drift monitoring and scheduled retraining.
- Add production MQTT authentication, ACLs, and TLS.
