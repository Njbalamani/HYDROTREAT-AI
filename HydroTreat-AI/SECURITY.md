# Security Policy

## Supported Version

| Version | Supported |
| --- | --- |
| `1.x` | Yes, for demonstration and development |
| Older | No |

## Reporting a Vulnerability

Do not open a public issue for a suspected vulnerability. Contact the maintainer through the GitHub profile:

https://github.com/Njbalamani

Include affected component, reproduction steps, impact, and any suggested remediation. Do not include live credentials or personal data. Allow reasonable time for triage before public disclosure.

## Security Scope

HYDROTREAT AI includes:

- JWT-authenticated human access.
- Device-key authentication for telemetry ingestion.
- Role checks for administrative and engineering actions.
- BCrypt password hashing and hashed device secrets.
- Audit logging for security-relevant actions.
- CORS allowlisting and rate limiting.
- Input validation and duplicate-reading rejection.

## Development Defaults

The Compose and Kubernetes examples are demonstration configurations:

- Demo user password is published for local evaluation.
- Mosquitto permits anonymous connections.
- HTTP is used locally.
- Secret placeholders must be replaced.
- Demo seeding creates synthetic plant data.

Never expose the demonstration stack directly to the public internet.

## Production Requirements

- Use TLS everywhere.
- Replace `JWT_SECRET`, `DB_PASSWORD`, `DEMO_PASSWORD`, MQTT credentials, and device secrets.
- Disable demo seeding and remove demo users.
- Enable Mosquitto authentication, ACLs, and TLS.
- Put rate limiting at a shared gateway or Redis layer.
- Add token revocation, refresh rotation, and MFA for privileged roles.
- Encrypt database storage and backups.
- Add dependency and container scanning.
- Centralize audit export and monitoring.

Full details are in `docs/SECURITY_AND_PRIVACY.md`.
