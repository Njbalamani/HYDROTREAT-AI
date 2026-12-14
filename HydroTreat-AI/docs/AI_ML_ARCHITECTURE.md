# AI/ML Architecture

## Purpose

The AI engine is an advisory prediction service for a synthetic water reclamation demonstrator. It never issues control commands to pumps, valves, blowers, chemical dosing, or disinfection equipment. Every response carries model identity, confidence, explanations, and a disclaimer.

## Architecture

```mermaid
flowchart LR
  UI[React predictions page] --> API[Spring Boot PredictionController]
  API --> CLIENT[AiClient]
  CLIENT --> FAST[FastAPI /v1/predict]
  FAST --> PRED[Predictor]
  PRED --> REG[ModelRegistry]
  REG --> PT[PyTorch water-quality MLP]
  REG --> PERF[scikit-learn performance]
  REG --> ANOM[scikit-learn anomaly]
  REG --> RISK[scikit-learn discharge risk]
  REG --> TREND[scikit-learn trend]
  PRED --> EXP[Feature attributions]
  FAST --> API
  API --> DB[(Prediction history)]
  API --> UI
```

## Implemented Prediction Types

| Type | Endpoint value | Model | Primary Output |
| --- | --- | --- | --- |
| Water quality | `water-quality` | PyTorch MLP | Effluent COD, BOD, TSS, NH4-N, pH |
| Performance | `performance` | Gradient boosting | Removal percentages and composite index |
| Anomaly | `anomaly` | Isolation model | Score and feature deviations |
| Discharge risk | `discharge-risk` | Classifier | Probability and risk band |
| Trend | `trend` | Regressor | Future COD estimate |

## Training Pipeline

```mermaid
flowchart TB
  GEN[Synthetic process generator] --> RAW[Generated feature and target table]
  RAW --> SPLIT[Deterministic train/test split]
  SPLIT --> PREP[Preprocessing and scaling]
  PREP --> TRAIN[Model training]
  TRAIN --> EVAL[Holdout evaluation]
  EVAL --> CARD[model_card.json]
  EVAL --> ART[PyTorch and joblib artifacts]
  ART --> REG[ModelRegistry]
```

Train:

```powershell
Set-Location ai-engine
python -m app.train --output models
```

The registry loads existing artifacts. If artifacts are missing and auto-training is enabled, it trains first.

Environment:

| Variable | Default | Meaning |
| --- | --- | --- |
| `HYDROTREAT_MODEL_DIR` | `ai-engine/models` | Artifact directory |
| `HYDROTREAT_AUTO_TRAIN` | `true` | Train if artifacts are absent |

## Inference Pipeline

```mermaid
sequenceDiagram
  participant BE as Backend
  participant API as FastAPI
  participant REG as Registry
  participant MOD as Model
  participant EXP as Explainer
  BE->>API: POST /v1/predict/{type}
  API->>API: Validate request
  API->>REG: ensure_loaded()
  REG-->>API: Artifacts
  API->>MOD: Predict
  MOD-->>API: Values and scores
  API->>EXP: Compute feature attributions
  EXP-->>API: Explanation summary
  API-->>BE: Predictions, confidence, disclaimer
```

## Input Contract

Features:

`ph`, `temperature_c`, `turbidity_ntu`, `dissolved_oxygen_mg_l`, `conductivity_us_cm`, `flow_rate_m3h`, `cod_in_mg_l`, `bod_in_mg_l`, `tss_in_mg_l`, `ammonia_n_mg_l`, `energy_kwh`, `chemical_dose_kg`, `inflow_m3h`, `hour_of_day`, `day_of_week`.

The backend sends operational features. The AI engine applies documented defaults and validation bounds for missing or malformed values. `hour_of_day` and `day_of_week` can be derived when absent.

## Data

- Generated deterministically by `ai-engine/app/data.py`.
- Labels come from engineering-inspired synthetic relationships.
- The data is not from a real plant.
- No personal or regulated environmental data is present.
- Training data is not committed as a large dataset; it is regenerated.

## Holdout Metrics

| Metric | Value |
| --- | --- |
| COD MAE | 4.0991 mg/L |
| BOD MAE | 1.9936 mg/L |
| TSS MAE | 2.4206 mg/L |
| NH4-N MAE | 0.6866 mg/L |
| pH MAE | 0.0967 |
| Performance COD removal MAE | 1.061 percentage points |
| Performance BOD removal MAE | 1.243 percentage points |
| Performance TSS removal MAE | 1.149 percentage points |
| Performance index MAE | 0.702 |
| Anomaly p95 | 0.53193 |
| Anomaly p99 | 0.58118 |
| Discharge-risk ROC AUC | 0.9815 |
| Trend future COD MAE | 4.9114 mg/L |

These numbers measure fit to the synthetic generator. They are not field accuracy claims.

## Explanations

- Water-quality output uses sensitivity-style feature attributions around the supplied vector.
- Anomaly output highlights features with the largest normalized deviation.
- Discharge risk includes contributing indicators.
- Explanation text is descriptive, not causal proof.

## Human Review

Predictions are stored with:

- model name and version;
- features and explanation JSON;
- confidence and horizon;
- synthetic marker;
- reviewed flag and reviewer note.

The review workflow does not change the model; it records operational judgement.

## Limitations

- No real plant data or laboratory validation.
- No uncertainty calibration against field outcomes.
- No drift detection or automated retraining schedule.
- No champion-challenger deployment.
- No guarantee of transferability across facilities.
- No direct environmental compliance determination.

## Test Coverage

`ai-engine/tests/test_api.py` verifies health and metadata, supported prediction types, input validation, and disclaimer presence. Current result: `4 passed`.

## Production Evolution

1. Add real time-series with validated laboratory labels.
2. Establish data contracts and drift monitoring.
3. Add model registry, signed artifacts, and deployment approvals.
4. Add shadow inference before promoting a model.
5. Add facility-specific calibration and uncertainty intervals.
6. Keep human approval mandatory for operational action.


