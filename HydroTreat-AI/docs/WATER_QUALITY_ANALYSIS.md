# Water Quality Analysis

## Implemented Analysis

HYDROTREAT AI analyzes water quality through four connected mechanisms:

1. Time-series sensor readings with plausible ranges and quality flags.
2. Operational removal and performance calculations.
3. Configurable limit evaluation against sample results.
4. Advisory AI predictions and anomaly scoring.

The platform does not perform laboratory analysis. Lab-derived sample results can be recorded, but the software does not validate analytical methods or accreditation.

## Analysis Pipeline

```mermaid
flowchart LR
  SENSOR[Device or simulator] --> VALIDATE[Validate identity, timestamp, range, duplicate]
  VALIDATE --> STORE[Store reading with unit and source]
  STORE --> ROLLUP[Hourly aggregates]
  STORE --> ALERT[Range alert]
  STORE --> DASH[Dashboard and sensor views]
  SAMPLE[Water sample] --> RESULT[Lab or field result]
  RULE[Configured limit] --> EVAL[Limit evaluation]
  RESULT --> EVAL
  EVAL --> REPORT[Compliance report]
  FEATURES[Process features] --> AI[Advisory prediction]
  AI --> REVIEW[Human review]
```

## Monitored Parameters

| Parameter | Measurement Type | Unit | Demo Valid Range | Where |
| --- | --- | --- | --- | --- |
| pH | `PH` | pH | 4.0 to 11.0 | Influent, effluent |
| Temperature | `TEMPERATURE` | degC | 5.0 to 45.0 | Aeration |
| Dissolved oxygen | `DISSOLVED_OXYGEN` | mg/L | 0.0 to 12.0 | Aeration basins A and B |
| Turbidity | `TURBIDITY` | NTU | 0.0 to 60.0 | Final effluent |
| Conductivity | `CONDUCTIVITY` | uS/cm | 0.0 to 5000.0 | Influent |
| Flow rate | `FLOW_RATE` | m3/h | 0.0 to 5000.0 | Influent, effluent |
| COD | `COD` | mg/L | 0.0 to 1200 influent; 0.0 to 300 effluent | Influent, effluent |
| BOD | `BOD` | mg/L | 0.0 to 600.0 | Influent |
| TSS | `TSS` | mg/L | 0.0 to 120.0 | Final effluent |
| Ammonia nitrogen | `AMMONIA_N` | mg/L | 0.0 to 50.0 | Final effluent |
| Energy | `ENERGY` | kWh | 0.0 to 5000.0 | Aeration train |

Additional enum types exist for nitrate nitrogen, ORP, residual chlorine, and sludge level, but the seeded demonstration does not populate sensors for all of them.

COD and BOD sensor names explicitly identify online estimates. Laboratory values are represented through sample results.

## Quality Flags

| Flag | Meaning |
| --- | --- |
| `GOOD` | Accepted for normal display and aggregation |
| `SUSPECT` | Low trust; investigate before decisions |
| `BAD` | Invalid or unusable |
| `MISSING` | Expected value absent |

The ingestion service can also raise a range alert when a value falls outside the configured sensor minimum or maximum.

## Calculations

### Removal Percentage

```text
((influent - effluent) / influent) * 100
```

Clamped to `-100..100`, rounded to two decimals, and null when inputs are missing, non-finite, or influent is not positive.

### Performance Index

Weighted from COD, BOD, and TSS removal:

```text
COD 45% + BOD 35% + TSS 20%
```

Missing terms reduce the weight denominator. The result is an operational ranking heuristic.

### Limit Evaluation

Each configured rule can define a minimum, maximum, or both. The result is:

- `WITHIN_LIMIT`
- `EXCEEDED`
- `UNKNOWN`

The demo rules are synthetic and not legal standards.

## Seeded Demo Limits

| Parameter | Rule | Unit |
| --- | --- | --- |
| pH | minimum 6.5, maximum 8.5 | pH |
| COD | maximum 125 | mg/L |
| BOD | maximum 25 | mg/L |
| TSS | maximum 35 | mg/L |
| Ammonia-N | maximum 10 | mg/L |

These values exercise the workflow only. The legal source field says they are synthetic demonstration thresholds.

## Statistics and History

The backend exposes raw readings, paged readings, hourly aggregates, and sensor statistics. The frontend visualizes recent trends and status.

## AI Analysis

- Water-quality model predicts effluent COD, BOD, TSS, NH4-N, and pH.
- Anomaly model scores unusual feature combinations.
- Discharge-risk model produces an advisory risk probability.
- Performance model predicts removal performance.
- Trend model estimates future COD.

Predictions are not laboratory results and are not certified compliance determinations.

## Classification and Contamination

### Implemented

- Limit status classification for sample results.
- Sensor status: active, inactive, calibration due.
- Quality flags.
- Anomaly score and feature deviations.
- Discharge-risk band from the AI model.

### Not Implemented

- Drinking-water potability classification
- Contaminant-specific identification
- Regulatory permit category assignment
- Laboratory method validation
- Real-time toxicity classification

## Analytical Limitations

- Sensor readings can drift, foul, or fail.
- Online COD and BOD are estimates, not reference methods.
- Demo valid ranges are engineering plausibility checks, not instrument specifications.
- No uncertainty interval is attached to sensor values.
- No automatic laboratory chain-of-custody workflow beyond sample metadata.
- No statistical process control or calibration correction is implemented.

## Data Integrity Rules

- Units are stored with the sensor and result.
- Timestamps are retained and stored in UTC.
- Source and synthetic labels are preserved.
- Duplicates are rejected.
- Out-of-range values are flagged and alerted, not silently corrected.
- Missing values are not imputed into stored readings.
