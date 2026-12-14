# Deployment

## Docker Compose

Prerequisites: Docker Desktop with the Linux engine running, at least 4 GB free memory, and ports `3000`, `5432`, `6379`, `8000`, `8080`, and `1883` available.

```powershell
Set-Location .\HydroTreat-AI
Copy-Item .env.example .env
docker compose config -q
docker compose up --build -d
```

Services:

| Service | URL or port |
| --- | --- |
| Web console | `http://localhost:3000` |
| Backend API | `http://localhost:8080/api` |
| Actuator health | `http://localhost:8080/actuator/health` |
| AI service | `http://localhost:8000` |
| PostgreSQL | `localhost:5432` |
| Redis | `localhost:6379` |
| MQTT | `localhost:1883` |

Start synthetic telemetry:

```powershell
docker compose --profile simulator up -d simulator
docker compose logs -f simulator
```

Stop:

```powershell
docker compose --profile simulator down
```

Remove data volumes only when intentionally resetting the demo:

```powershell
docker compose down -v
```

## Kubernetes

1. Build and push images:

   ```powershell
   docker build -t registry.example.com/hydrotreat-ai/backend:1.0.0 .\backend
   docker build -t registry.example.com/hydrotreat-ai/ai-engine:1.0.0 .\ai-engine
   docker build -t registry.example.com/hydrotreat-ai/frontend:1.0.0 .\frontend
   ```

2. Update image names, hostname, storage class, and secrets in `infra/k8s/hydrotreat.yaml`.

3. Apply:

   ```powershell
   kubectl apply -f infra\k8s\hydrotreat.yaml
   kubectl -n hydrotreat rollout status deployment/backend
   kubectl -n hydrotreat rollout status deployment/frontend
   ```

4. Expose the console through an ingress controller or port-forward:

   ```powershell
   kubectl -n hydrotreat port-forward svc/frontend 3000:80
   ```

## Required Production Changes

- Replace every demo secret and the seed password.
- Disable open MQTT access and configure authentication and TLS.
- Set `SEED_DEMO_DATA=false` for deployments that must not contain demo users or synthetic history.
- Use a managed PostgreSQL service with backups and point-in-time recovery.
- Put TLS termination and a web application firewall in front of the console.
- Move model artifacts to versioned object storage or a model registry.
- Replace in-process rate limiting and schedulers before scaling backend replicas.
- Add centralized logs, metrics, traces, and alerting.

## Health Checks

- Backend: `/actuator/health`, `/actuator/health/readiness`, `/actuator/health/liveness`
- AI service: `/health`
- Frontend: `/`
- PostgreSQL: `pg_isready`
- Redis: `redis-cli ping`

## Backup and Recovery

- Back up PostgreSQL, `.env` secrets from a secure store, model artifacts, and Kubernetes manifests.
- The Compose named volume `hydrotreat-ai_postgres-data` contains demo database state.
- A restore should be tested against a disposable namespace before production use.

## Troubleshooting

- Docker pipe unavailable: start Docker Desktop and confirm `docker info` succeeds.
- Backend waits for AI health: verify `docker compose logs ai-engine` and model artifact presence.
- Login fails after changing `DEMO_PASSWORD`: existing seeded password hashes are not recreated automatically; reset the demo database volume.
- Telemetry rejected: confirm the sensor tag belongs to the device key and timestamps are unique per sensor.
- WebSocket fails behind a proxy: preserve `Upgrade` and `Connection` headers and a long read timeout.

