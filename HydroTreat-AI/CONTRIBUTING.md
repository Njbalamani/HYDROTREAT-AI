# Contributing to HYDROTREAT AI

HYDROTREAT AI is an engineering demonstrator for water treatment monitoring, water quality analysis, and advisory AI. Contributions must preserve the project's honesty boundaries: no unverified regulatory claims, no fabricated field accuracy, and no automatic process control.

## Development Workflow

1. Create a focused branch from `main`.
2. Keep changes small and explain the engineering intent.
3. Preserve sensor units, timestamps, source labels, and synthetic/measured/predicted distinctions.
4. Add or update tests for behavioral changes.
5. Run the verification commands below.
6. Open a pull request with the problem, approach, validation, and limitations.

## Verification

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
& 'C:\Users\bmani\AppData\Local\Temp\opencode\maven\apache-maven-3.9.9\bin\mvn.cmd' -f backend\pom.xml test
python -m pytest ai-engine\tests -q
D:\nodejs\npm.cmd --prefix frontend run build
docker compose config -q
```

Use equivalent paths on other machines. A contribution is not complete if a required verification step is skipped without an explanation.

## Engineering Rules

- Do not commit secrets, tokens, real personal data, or production plant data.
- Do not add a dependency without a clear need and license review.
- Do not relabel simulated data as measured data.
- Do not claim laboratory validation, regulatory compliance, or drinking-water certification without evidence.
- Do not add autonomous equipment control without a separate safety design.
- Keep API changes backward-aware and document them in `CHANGELOG.md`.
- Preserve the MIT license and author attribution.

## Water Data Integrity

- Keep measurement units explicit.
- Validate plausible ranges at ingestion.
- Retain original timestamps and quality flags.
- Distinguish `synthetic`, measured, and predicted records.
- Reject duplicates rather than silently overwriting history.
- Document uncertainty and model limitations.

## Security Reports

Do not open a public issue for a vulnerability. Follow `SECURITY.md`.

## Code Style

- Java: conventional Spring Boot package structure, constructor injection, explicit DTOs.
- Python: typed, deterministic, side-effect-aware modules; avoid hidden global state.
- TypeScript: strict typing, shared API types, accessible interactive controls.
- Documentation: accurate, concise, and linked to real implementation.

## License

By contributing, you agree that your contribution is licensed under the repository's MIT License.

