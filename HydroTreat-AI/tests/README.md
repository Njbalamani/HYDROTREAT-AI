# Tests

The application keeps executable tests next to the code they verify. This directory is the cross-module verification entry point.

| Layer | Canonical location | Command |
| --- | --- | --- |
| Backend | `backend/src/test/java` | Maven `test` |
| AI service | `ai-engine/tests` | pytest |
| Frontend | TypeScript and Vite build | npm `run build` |
| Simulator | Python syntax check plus runtime smoke | `py_compile` and script execution |
| Integration | `scripts/smoke-test.ps1` | Live HTTP smoke test |
| Security behavior | Backend integration tests | Authentication, device access, validation |

## Run Everything

```powershell
& .\tests\run-all.ps1
```

The script accepts non-default executable paths:

```powershell
& .\tests\run-all.ps1 -Maven 'mvn.cmd' -Python 'python' -Npm 'npm.cmd'
```

## Live Smoke Test

Run after the Compose stack is healthy:

```powershell
& .\scripts\smoke-test.ps1
```

It checks the frontend, backend health, AI health, login, and plant list.

## Actual Verified Results

| Check | Result |
| --- | --- |
| Backend suite | 10 passed |
| AI suite | 4 passed |
| Frontend production build | Passed |
| Compose configuration | Valid |
| Kubernetes YAML parse | Valid |
| Mermaid diagrams | 39 rendered successfully |
| SVG artwork and sample JSON | Parsed successfully |
| Docker image build and live stack | Not run because the Docker daemon was unavailable |

Tests are not padded with duplicate assertions. Areas without automated coverage are listed in `docs/TESTING.md`.
