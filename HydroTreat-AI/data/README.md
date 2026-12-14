# Data

This directory contains safe, synthetic sample data for development and documentation.

| File | Purpose |
| --- | --- |
| `sample-telemetry.json` | Example two-device telemetry payload with units and synthetic labeling |

## Data Rules

- No real utility, customer, personal, or regulated environmental data is included.
- Generated readings are synthetic and must remain labeled.
- Model training data is generated deterministically by `ai-engine/app/data.py`.
- Trained model artifacts live in `ai-engine/models` and are not hidden inside this directory.
- Do not place production data, credentials, laboratory records, or private plant information in the repository.

## Regenerate Simulation Data

```powershell
python integrations\simulator\simulate.py --once
```

The simulator sends to the backend and does not write this sample file. `sample-telemetry.json` is an illustrative payload that matches the ingest contract.



