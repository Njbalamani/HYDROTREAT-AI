# Testing

## Strategy

Verification is layered: unit and integration tests for backend behavior, API tests for the AI service, a production frontend build and TypeScript check, simulator syntax validation, Compose parsing, Kubernetes YAML parsing, and a manual live smoke script.

The project does not claim end-to-end runtime verification when Docker is unavailable.

## Test Locations

| Layer | Location | Command |
| --- | --- | --- |
| Backend | `backend/src/test/java` | Maven `test` |
| AI service | `ai-engine/tests` | `pytest` |
| Frontend | `frontend/src` | `npm run build` |
| Simulator | `integrations/simulator` | `py_compile` |
| Live smoke | `scripts/smoke-test.ps1` | PowerShell |
| Cross-module | `tests/run-all.ps1` | PowerShell |

## Run All

```powershell
Set-Location .\HydroTreat-AI
& .\tests\run-all.ps1
```

Non-default tools:

```powershell
& .\tests\run-all.ps1 -Maven "mvn.cmd" -Python "python" -Npm "npm.cmd"
```

## Backend

Covered behavior:

- authentication and token handling;
- role restrictions;
- device authentication;
- telemetry ingestion validation;
- duplicate reading rejection;
- process and dashboard responses;
- prediction persistence and review;
- AI client failure handling;
- cross-plant and ownership boundaries.

Actual result: `10 tests` passed.

Run directly:

```powershell
& "C:\Users\bmani\AppData\Local\Temp\opencode\maven\apache-maven-3.9.9\bin\mvn.cmd" -B -f backend\pom.xml test
```

## AI Service

`ai-engine/tests/test_api.py` covers:

- health and model metadata;
- every supported prediction type;
- malformed request rejection;
- disclaimer presence.

Actual result: `4 passed`.

Run directly:

```powershell
Set-Location ai-engine
python -m pytest tests -q
```

## Frontend

The production build validates TypeScript compilation, imports, and Vite bundling.

```powershell
npm --prefix frontend run build
```

Actual result: build passed. Output was approximately 1.35 MB JavaScript and 50 kB CSS before gzip.

## Simulator

```powershell
python -m py_compile integrations\simulator\simulate.py
```

The simulator supports HTTP publication and optional MQTT publication through `paho-mqtt`. Syntax validation passes. It was not run against a live backend in this environment.

## Compose and Kubernetes

```powershell
docker compose config -q
```

Passed with `compose-valid`.

Kubernetes manifest parsing used Python PyYAML and reported `k8s-yaml-valid`. It is not a schema validation or cluster deployment test.

All 39 Mermaid diagrams in the Markdown documentation were extracted and rendered with Mermaid CLI 12.2.0. All rendered successfully. SVG artwork, the sample telemetry JSON, Compose configuration, and local Markdown links were also validated.

## Live Smoke Test

After starting a healthy stack:

```powershell
& .\scripts\smoke-test.ps1
```

This checks the frontend, backend health, AI health, login, and plant list.

The live stack was not run because the Docker daemon was unavailable.

## Environment Constraints

- Docker error: `failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine`.
- No live database, MQTT broker, backend, AI container, or full frontend-to-backend run was verified.
- The login screenshot was captured from a running frontend development server and is an actual UI capture.
- No dashboard screenshot is claimed because the backend and database were not running.

## Not Automatically Tested

- MQTT end-to-end delivery
- WebSocket reconnect behavior
- Retention scheduler deletion
- Device offline scheduler
- Kubernetes scheduling and readiness
- Nginx TLS termination
- Browser accessibility audit
- Load, stress, soak, and security penetration testing
- Real sensor hardware integration

## Result Standard

A step is reported as passed only if its command completed successfully in this environment. Blocked steps are reported as blocked with the exact reason.


