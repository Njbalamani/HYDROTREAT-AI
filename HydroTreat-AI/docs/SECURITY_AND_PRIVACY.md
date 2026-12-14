# Security and Privacy

## Security Model

- Human users authenticate with username and password and receive an HS256 JWT.
- JWTs expire after the configured TTL, default 3600 seconds.
- Roles are `ADMIN`, `ENGINEER`, `OPERATOR`, and `VIEWER`.
- Devices authenticate to ingress endpoints with `X-Device-Key` and `X-Device-Secret`.
- Device secrets are stored as hashes. Registration returns the plaintext secret once.
- Passwords are stored with BCrypt.
- The backend is stateless and does not require a server-side session.
- High-value actions are written to the audit log.

## Authorization

| Area | ADMIN | ENGINEER | OPERATOR | VIEWER |
| --- | --- | --- | --- | --- |
| Read dashboards and twin | yes | yes | yes | yes |
| Ingest via device credentials | device only | device only | device only | device only |
| Create process/compliance/incident records | yes | yes | limited | no |
| Review predictions and reports | yes | yes | no | no |
| Register devices | yes | no | no | no |
| Read audit log | yes | no | no | no |

The frontend hides unavailable navigation, but backend annotations enforce access.

## Transport and Headers

- Deploy behind TLS. Compose is a local development stack and serves HTTP.
- Nginx serves `X-Content-Type-Options`, `X-Frame-Options`, and `Referrer-Policy`.
- CORS is allowlisted through `CORS_ORIGINS`.
- API responses use JSON and do not expose stack traces in production configuration.
- There is no Content-Security-Policy or HSTS header in the supplied configuration. Add them at the TLS edge.

## Secrets

Never commit real secrets. Replace all demo values:

- `JWT_SECRET`
- `DB_PASSWORD`
- `DEMO_PASSWORD`
- `MQTT_PASSWORD`
- Device secrets
- Kubernetes `hydrotreat-secrets`

Use a secret manager or Kubernetes Secret with encryption at rest. Rotate JWT and device secrets after any suspected exposure.

## Ingestion Protections

- Device identity is checked on every ingest request.
- The sensor must belong to the authenticated device.
- Readings outside configured valid ranges are flagged in ingestion logic.
- Duplicate `(sensor, recordedAt)` readings are rejected.
- Per-device reading rate limits are enforced.
- MQTT messages are validated through the same ingestion service.

## Audit

The audit log records authentication, device registration, report lifecycle, incident and maintenance activity, prediction review, and rule changes. Audit reads require `ADMIN`.

## Threat Boundaries

```mermaid
flowchart LR
  U[User browser] -->|TLS required| EDGE[TLS or reverse proxy]
  EDGE --> API[Backend]
  D[Device] -->|Device credentials| ING[Ingestion]
  ING --> API
  API -->|Prepared JPA queries| DB[(PostgreSQL)]
  API -->|Internal service call| AI[AI engine]
  API --> AUD[(Audit events)]
```

Demo Compose is a local HTTP stack. It is not hardened for exposure to an untrusted network.

## Privacy

The supplied dataset is synthetic and contains no real customer, employee, or environmental monitoring records.

The application stores account identity, role, device metadata, operational records, audit events, and free-text notes. Free-text fields could contain personal or sensitive information if an operator enters it. Do not enter personal data into the demo.

For a real deployment:

- Collect only operational data needed for the stated purpose.
- Restrict free-text fields and define retention for audit and incident records.
- Encrypt transport and backups.
- Provide access, correction, export, and deletion procedures where applicable.
- Define a legal basis and jurisdiction-specific retention schedule.
- Avoid placing credentials, personal data, or confidential plant details in notes or logs.

## Known Gaps

- No refresh token, token revocation list, or multi-factor authentication.
- In-process fixed-window rate limiting is not shared across replicas.
- Demo Mosquitto permits anonymous connections.
- No malware scanning because the product has no file upload path.
- No external identity provider, SSO, or SCIM.
- No field-level encryption for database contents beyond secret hashing.
- No production SIEM integration.
- No penetration test or formal threat-model sign-off has been completed.

## Recommended Hardening

1. Replace demo secrets and disable demo seeding.
2. Enable MQTT authentication, ACLs, and TLS.
3. Move rate limiting to a shared gateway or Redis-backed limiter.
4. Add token revocation and short-lived access tokens with refresh rotation.
5. Add dependency scanning, container image scanning, and signed images.
6. Add centralized audit export with tamper-evident storage.
7. Require MFA for `ADMIN` and `ENGINEER` accounts.
8. Run an independent security review before connecting real plant data.
