# Data Processing

## Processing Principle

Water data is accepted only through an authenticated device path, validated against sensor configuration, stored without silent scientific modification, and labeled by source and synthetic status.

## Ingestion Paths

```mermaid
flowchart LR
  HTTP[HTTP single or batch] --> AUTH[Device authentication]
  MQTT[MQTT telemetry] --> AUTH
  AUTH --> OWNER{Device owns sensor?}
  OWNER -- no --> REJECT[Reject]
  OWNER -- yes --> DUPE{Duplicate timestamp?}
  DUPE -- yes --> REJECT
  DUPE -- no --> RANGE{Range valid?}
  RANGE -- no --> ALERT[Store and alert]
  RANGE -- yes --> STORE[Store reading]
  STORE --> WS[WebSocket publish]
  STORE --> TOUCH[Update device last seen]
```

## HTTP Contract

Single:

```http
POST /api/ingest/readings
X-Device-Key: htk_edge02
X-Device-Secret: <secret>
Content-Type: application/json
```

Batch:

```http
POST /api/ingest/batch
```

Batch limit: 100 readings.

## MQTT Contract

Topic:

```text
hydrotreat/{plantCode}/{deviceKey}/telemetry
```

Payload includes `sensorTag`, `recordedAt`, `value`, `deviceKey`, `deviceSecret`, `synthetic`, and `qualityFlag`.

## Validation

| Check | Behavior |
| --- | --- |
| Device credentials | Reject missing or invalid |
| Sensor exists | Reject unknown tag |
| Sensor ownership | Reject if not assigned to device |
| Timestamp | Default to current time if absent |
| Duplicate | Reject same sensor and timestamp |
| Range | Store, flag, and raise alert if outside min/max |
| Rate limit | Reject when the configured device window is exceeded |
| Quality flag | Default `GOOD`; accepts `SUSPECT`, `BAD`, `MISSING` |
| Synthetic | Preserved as supplied |

## Transformations

Allowed transformations are limited and transparent:

- timestamp defaulting when absent;
- unit retained from sensor metadata;
- removal percentage calculation from process values;
- hourly aggregation for rollups;
- limit evaluation against configured rules;
- prediction feature defaults inside the AI service.

No scientific measurement is silently corrected, imputed, or rescaled.

## Storage

Raw readings:

- sensor;
- recorded time;
- value;
- quality flag;
- source;
- synthetic;
- received time.

Hourly rollups:

- bucket start;
- average;
- minimum;
- maximum;
- standard deviation;
- count.

## Streaming

After successful ingestion, the reading is published to authenticated WebSocket clients. The frontend updates live telemetry state and connection indicator.

## Retention

The retention scheduler deletes raw readings older than the configured window. Default: 90 days.

The demonstration retention policy is not a legal records schedule.

## Data Quality

Quality indicators:

- quality flag;
- sensor status;
- calibration due date;
- range alert;
- synthetic flag;
- device last-seen time;
- source.

## Failure Handling

| Failure | Result |
| --- | --- |
| Malformed JSON | 400 response |
| Missing device headers | 401 response |
| Invalid device secret | 401 response |
| Sensor not owned by device | 400 response |
| Duplicate timestamp | 409 response |
| Rate limit | 429 response |
| MQTT broker unavailable | HTTP ingestion remains available |
| WebSocket unavailable | Data persists; live UI retries |

## Data Integrity Gaps

- No schema registry for MQTT payload versions.
- No edge buffering.
- No late-arrival correction workflow.
- No dead-letter queue.
- No checksum or message signature beyond device credentials.
- No automated outlier correction, by design.

## AI Data Processing

The AI service converts the request into the canonical 15-feature vector, applies documented defaults if fields are missing, derives hour and weekday when absent, and returns predictions with explanations. The model does not write telemetry or modify source records.
