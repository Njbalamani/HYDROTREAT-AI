# Troubleshooting

## Docker daemon unavailable

Symptom:

```text
failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine
```

Cause: Docker Desktop is not running or the Linux engine pipe is missing.

Resolution:

1. Start Docker Desktop.
2. Wait for the engine to report running.
3. Confirm with `docker info`.
4. Retry `docker compose up --build`.

Do not report container or live-stack verification while this fails.

## Port already in use

Common ports: `3000`, `5173`, `5432`, `6379`, `8000`, `8080`, `1883`.

```powershell
Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue
```

Stop the conflicting process or change the port in `.env`/Compose.

## Backend cannot connect to PostgreSQL

Checks:

```powershell
docker compose ps postgres
docker compose logs postgres
```

Verify `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, and `DB_PASSWORD`. In Compose the host is the service name `postgres`. On the host it is usually `localhost`.

## Flyway migration failure

Symptoms include checksum mismatch or a failed migration.

- Never edit an applied migration in a persistent database.
- For disposable demo data, recreate the volume.
- For retained data, back up and add a new corrective migration.

```powershell
docker compose down -v
docker compose up --build
```

`down -v` deletes demo data. Use it only when data loss is acceptable.

## Login fails

Use the seeded users:

| Username | Role |
| --- | --- |
| `admin` | ADMIN |
| `engineer` | ENGINEER |
| `operator` | OPERATOR |
| `viewer` | VIEWER |

Password: `HydroDemo!2026`

Checks:

- seeder completed;
- backend can reach the database;
- JWT secret is set;
- browser is calling the configured API URL;
- account is not locked.

## AI service unavailable

Check:

```powershell
Invoke-RestMethod http://localhost:8000/health
```

Verify model artifacts in `ai-engine/models` or set `HYDROTREAT_AUTO_TRAIN=true`. The first auto-train can take time.

If the backend returns `503`, inspect `AI_SERVICE_URL` and AI container logs. Prediction failures are stored as failed requests where supported and surfaced to the UI.

## Model artifacts missing

```powershell
Set-Location ai-engine
python -m app.train --output models
```

Restart the AI service afterward.

## Frontend build fails

```powershell
npm --prefix frontend install
npm --prefix frontend run build
```

On PowerShell, use `npm.cmd` if script execution policy blocks `npm.ps1`.

Common causes:

- stale dependencies;
- TypeScript type error;
- missing import;
- API base URL misconfiguration.

## Frontend API requests fail

Verify:

- backend is on the expected host/port;
- `VITE_API_BASE_URL` is correct for the browser;
- CORS allows the frontend origin;
- JWT is present;
- reverse proxy forwards `/api` and `/ws`.

## WebSocket does not connect

Check:

- URL: `/ws/telemetry?token=<jwt>`;
- token is valid;
- proxy supports WebSocket upgrade;
- backend is reachable;
- browser console shows reconnect attempts.

## Device ingestion rejected

| Response | Likely cause |
| --- | --- |
| 401 | Missing or wrong `X-Device-Key`/`X-Device-Secret` |
| 400 | Sensor tag unknown or not assigned to the device |
| 409 | Duplicate sensor timestamp |
| 429 | Device rate limit exceeded |

Verify seeded device credentials in the project documentation. Never commit real secrets.

## MQTT does not deliver

Checks:

- broker is running;
- topic is `hydrotreat/{plantCode}/{deviceKey}/telemetry`;
- payload includes device key and secret;
- device is registered;
- broker credentials match configuration;
- simulator has `paho-mqtt` installed.

HTTP ingestion can be used to isolate MQTT from ingestion problems.

## Range alerts appear unexpectedly

A reading outside the sensor minimum/maximum is stored and alerted. Confirm the sensor unit and configured bounds before assuming the device is faulty.

## No dashboard data

- Confirm the seeder ran.
- Confirm the selected plant is `RWP-01`.
- Check the backend dashboard endpoint with a valid token.
- Confirm the sensor history window contains seeded readings.

## Kubernetes pods fail to start

```powershell
kubectl get pods
kubectl describe pod <pod>
kubectl logs <pod>
```

Check image names, image pull policy, ConfigMap/Secret values, PVC support, readiness probes, and whether the cluster can pull the images.

The manifest was YAML-parsed, not deployed in this environment.

## Documentation or asset links broken

Use repository-relative paths. From a file in `docs/`, images are under `../assets/`. Do not use local absolute paths in committed Markdown.

## Git push rejected

- Confirm remote: `git remote -v`.
- Confirm branch: `git branch --show-current`.
- Pull or rebase only when history exists.
- Never force push to `main`.
- Authenticate with the configured credential manager.

If the remote is empty, a normal first push is expected.

