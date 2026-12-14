# Integrations

HYDROTREAT AI has one implemented external integration package in this directory:

| Integration | Path | Transport | Purpose |
| --- | --- | --- | --- |
| Process telemetry simulator | `integrations/simulator/` | HTTP batch and MQTT | Generate deterministic synthetic readings for the demo plant |

## Telemetry Simulator

The simulator publishes two device profiles:

- `htk_simulator01`: aeration temperature, dissolved oxygen, and energy.
- `htk_edge02`: inlet/effluent pH, turbidity, conductivity, flow, COD, BOD, TSS, and ammonia.

HTTP mode:

```powershell
$env:BACKEND_URL = 'http://localhost:8080'
python integrations\simulator\simulate.py --interval 15
```

HTTP and MQTT:

```powershell
python integrations\simulator\simulate.py --backend http://localhost:8080 --mqtt --mqtt-host localhost --interval 15
```

One shot:

```powershell
python integrations\simulator\simulate.py --once
```

Docker Compose:

```powershell
docker compose --profile simulator up -d simulator
```

The simulator uses the demo device secrets from `simulator.py` unless environment variables override them. All readings are synthetic.

## Not Implemented

No SCADA, historian, LIMS, ERP, CMMS, GIS, cloud IoT platform, or billing integration is implemented. Add those as separate adapters with authentication, retries, dead-letter handling, and observability.




