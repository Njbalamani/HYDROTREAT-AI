# Environmental Monitoring

## Scope

Environmental monitoring in HYDROTREAT AI covers operational environmental records, incidents, sludge handling, sample results, configured limit evaluation, advisory discharge risk, and report review.

This is not a certified environmental monitoring system.

## Environmental Workflow

```mermaid
flowchart LR
  TELEMETRY[Water quality telemetry] --> DASH[Operations dashboard]
  PROCESS[Process records] --> DASH
  INCIDENT[Environmental incident] --> REVIEW[Investigation and corrective action]
  SLUDGE[Sludge records] --> TRACK[Destination and transport tracking]
  SAMPLE[Water samples] --> RESULT[Quality results]
  RULE[Demo rules] --> LIMIT[Limit evaluation]
  RESULT --> LIMIT
  LIMIT --> REPORT[Compliance report]
  AI[Discharge-risk model] --> REVIEW
  REPORT --> APPROVAL[Human review and approval]
```

## Incidents

Fields:

- code
- incident type
- severity
- occurred and reported times
- description
- status
- corrective action
- reporter
- closure time

Statuses:

`OPEN`, `INVESTIGATING`, `RESOLVED`, `CLOSED`.

The API supports list, create, and update. Updates are audited.

## Sludge and Biosolids

Record types:

`PRODUCTION`, `PROCESSING`, `STORAGE`, `TRANSPORT`, `DISPOSAL`.

Fields include quantity in kg, dry solids percentage, destination, contractor, and transport reference. Summary aggregation exposes period totals.

The platform does not classify biosolids under a real regulatory framework.

## Water Samples and Results

Samples capture:

- plant and optional stage or sensor;
- unique sample code;
- sampling time;
- sampler;
- sampling point;
- sample type: grab, composite, continuous;
- notes.

Results capture:

- parameter;
- value and unit;
- method;
- laboratory;
- analysis time;
- preliminary/final/rejected status;
- within-limit/exceeded/unknown status;
- notes.

## Compliance Rules

Demo rules:

| Parameter | Bounds | Unit |
| --- | --- | --- |
| pH | 6.5 to 8.5 | pH |
| COD | maximum 125 | mg/L |
| BOD | maximum 25 | mg/L |
| TSS | maximum 35 | mg/L |
| Ammonia-N | maximum 10 | mg/L |

The jurisdiction is `DEMO-JURISDICTION (illustrative, non-legal)`. The legal source field explicitly says the threshold is synthetic and must be replaced with a real permit limit.

## Compliance Reports

Report states:

`DRAFT` -> `PENDING_REVIEW` -> `APPROVED` or `REJECTED`.

Reports contain summary JSON, findings JSON, generator, period, reviewer, review time, and approval notes. Report generation and review are audited.

## Discharge Risk

The AI service returns advisory probability, risk band, contributing indicators, confidence, and disclaimer. The backend stores the output as a prediction record. The result is not a permit determination and does not authorize discharge.

## Environmental Data Integrity

- Synthetic demo data is labeled.
- Sample timestamps are preserved.
- Units are explicit.
- Results retain method and laboratory context when supplied.
- Limit status is generated from configured rules.
- Missing results are not invented.
- Out-of-range telemetry is alerted rather than corrected.

## Not Implemented

- Real regulatory reporting formats.
- Electronic signature compliance.
- Laboratory information management integration.
- Continuous emissions or effluent monitoring certification.
- Environmental sampling schedule automation.
- GIS or watershed modeling.
- Carbon or energy sustainability reporting.
- Chain-of-custody signatures.

## Appropriate Interpretation

The platform demonstrates how environmental data and workflows can be organized. It does not establish that water is safe, compliant, or suitable for any regulated use.
