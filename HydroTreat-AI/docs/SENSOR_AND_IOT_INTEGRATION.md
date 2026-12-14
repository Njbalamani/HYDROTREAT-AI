# Sensor and IoT Integration

## Device Authentication

Devices use two headers on HTTP ingestion:

```http
X-Device-Key: htk_simulator01
X-Device-Secret: hts_hydro_sim_secret_2026
```

Demo devices:

| Device | Key | Sensors |
| --- | --- | --- |
| SIM-01 | `htk_simulator01` | `SEN-TEMP-AER`, `SEN-DO-AER1`, `SEN-DO-AER2`, `SEN-ENERGY` |
| EDGE-02 | `htk_edge02` | Influent, effluent, flow, turbidity, COD, BOD, TSS, ammonia, conductivity |

Secrets are demo values and must be replaced. Device registration through the API is `ADMIN` only and returns a one-time plaintext secret.

## HTTP Batch

```http
POST /api/ingest/batch
Content-Type: application/json
X-Device-Key: htk_edge02
X-Device-Secret: <secret>
```

```json
[
  {
    "sensorTag": "SEN-PH-EFF",
    "recordedAt": "2026-12-13T14:30:00Z",
    "value": 7.08,
    "qualityFlag": "GOOD",
    "synthetic": true
  }
]
```

Limits:

- Maximum 100 readings per batch.
- Sensor must be assigned to the authenticated device.
- `(sensorTag, recordedAt)` duplicates are rejected.
- Values are range-checked and can raise an alert.
- The default per-device limit is 600 readings per minute.

## MQTT

Topic:

```text
hydrotreat/{plantCode}/{deviceKey}/telemetry
```

Example topic:

```text
hydrotreat/RWP-01/htk_edge02/telemetry
```

Payload:

```json
{
  "sensorTag": "SEN-TURB-EFF",
  "recordedAt": "2026-12-13T14:30:00Z",
  "value": 6.1,
  "deviceKey": "htk_edge02",
  "deviceSecret": "<secret>",
  "synthetic": true,
  "qualityFlag": "GOOD"
}
```

The backend subscribes to `hydrotreat/+/+/telemetry` and validates the embedded device credentials. MQTT is optional outside the Docker stack and is disabled by default in `application.yml`.

## Simulator

HTTP only:

```powershell
python integrations\simulator\simulate.py --backend http://localhost:8080 --interval 15
```

HTTP and MQTT:

```powershell
python integrations\simulator\simulate.py --backend http://localhost:8080 --mqtt --mqtt-host localhost --interval 15
```

One shot:

```powershell
python integrations\simulator\simulate.py --once
```

All generated readings are labeled `synthetic: true`. The model uses baseline values with diurnal variation, bounded noise, and slow drift.

## Real-Time WebSocket

Authorized users can subscribe to accepted readings:

```text
ws://localhost:8080/ws/telemetry?token=<jwt>
```

The frontend updates the live telemetry state from this stream. The stream is a display mechanism only; persistence happens before publication.

```mermaid
sequenceDiagram
  participant Device
  participant API as Backend ingestion
  participant DB as PostgreSQL
  participant WS as WebSocket
  participant UI as Frontend
  Device->>API: Authenticated reading
  API->>API: Validate ownership, timestamp, range
  API->>DB: Commit reading
  API->>WS: Publish accepted reading
  WS-->>UI: Live update
```

## Production Requirements

- Unique per-device credentials and rotation.
- TLS for broker and HTTP ingress.
- Broker ACLs restricting each device to its own topic.
- Clock synchronization and replay protection.
- Quality flags from the actual sensor gateway.
- Buffering at the edge for network outages.
- Dead-letter handling and observability for rejected readings.
- Certificate-based device identity where hardware supports it.




