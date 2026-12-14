import argparse
import json
import math
import os
import random
import signal
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone

PROFILES = {
    "htk_simulator01": {
        "secret": os.getenv("SIMULATOR01_SECRET", "hts_hydro_sim_secret_2026"),
        "tags": ["SEN-TEMP-AER", "SEN-DO-AER1", "SEN-DO-AER2", "SEN-ENERGY"],
    },
    "htk_edge02": {
        "secret": os.getenv("EDGE02_SECRET", "hts_edge02_secret_2026"),
        "tags": [
            "SEN-PH-INLET", "SEN-PH-EFF", "SEN-TURB-EFF", "SEN-COND-INLET",
            "SEN-FLOW-IN", "SEN-FLOW-EFF", "SEN-COD-IN", "SEN-COD-EFF",
            "SEN-BOD-IN", "SEN-TSS-EFF", "SEN-NH4-EFF",
        ],
    },
}

BASE = {
    "SEN-PH-INLET": 7.25, "SEN-PH-EFF": 7.05, "SEN-TEMP-AER": 21.4,
    "SEN-DO-AER1": 2.35, "SEN-DO-AER2": 2.05, "SEN-TURB-EFF": 6.2,
    "SEN-COND-INLET": 1460.0, "SEN-FLOW-IN": 1780.0, "SEN-FLOW-EFF": 1685.0,
    "SEN-COD-IN": 428.0, "SEN-COD-EFF": 23.5, "SEN-BOD-IN": 188.0,
    "SEN-TSS-EFF": 11.8, "SEN-NH4-EFF": 3.1, "SEN-ENERGY": 1275.0,
}

NOISE = {
    "SEN-PH-INLET": 0.05, "SEN-PH-EFF": 0.035, "SEN-TEMP-AER": 0.35,
    "SEN-DO-AER1": 0.10, "SEN-DO-AER2": 0.09, "SEN-TURB-EFF": 0.45,
    "SEN-COND-INLET": 18.0, "SEN-FLOW-IN": 24.0, "SEN-FLOW-EFF": 22.0,
    "SEN-COD-IN": 9.0, "SEN-COD-EFF": 1.0, "SEN-BOD-IN": 6.0,
    "SEN-TSS-EFF": 0.65, "SEN-NH4-EFF": 0.13, "SEN-ENERGY": 22.0,
}


def sensor_value(tag, tick):
    hour = datetime.now(timezone.utc).hour + datetime.now(timezone.utc).minute / 60.0
    diurnal = math.sin((hour - 6.0) / 24.0 * 2.0 * math.pi)
    factor = 1.0 + 0.035 * diurnal
    if tag in {"SEN-DO-AER1", "SEN-DO-AER2"}:
        factor = 1.0 - 0.06 * diurnal
    if tag == "SEN-ENERGY":
        factor = 1.0 + 0.08 * diurnal
    drift = 1.0 + 0.015 * math.sin(tick / 17.0)
    value = BASE[tag] * factor * drift + random.gauss(0.0, NOISE[tag])
    if tag.startswith("SEN-PH"):
        value = min(8.6, max(6.3, value))
    return round(value, 3)


def payload(profile, secret, tick):
    recorded = datetime.now(timezone.utc).isoformat().replace("+00:00", "Z")
    return [
        {
            "sensorTag": tag,
            "recordedAt": recorded,
            "value": sensor_value(tag, tick),
            "qualityFlag": "GOOD",
            "synthetic": True,
        }
        for tag in PROFILES[profile]["tags"]
    ], recorded


def post_batch(base_url, profile, secret, body):
    request = urllib.request.Request(
        base_url.rstrip("/") + "/api/ingest/batch",
        data=json.dumps(body).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "X-Device-Key": profile,
            "X-Device-Secret": secret,
        },
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=15) as response:
        return response.status, len(json.loads(response.read().decode("utf-8")))


def publish_mqtt(client, plant_code, profile, secret, body, recorded):
    for item in body:
        message = {
            "sensorTag": item["sensorTag"],
            "recordedAt": recorded,
            "value": item["value"],
            "deviceKey": profile,
            "deviceSecret": secret,
            "synthetic": True,
            "qualityFlag": "GOOD",
        }
        client.publish(f"hydrotreat/{plant_code}/{profile}/telemetry", json.dumps(message), qos=1)


def main():
    parser = argparse.ArgumentParser(description="Synthetic HYDROTREAT telemetry simulator")
    parser.add_argument("--backend", default=os.getenv("BACKEND_URL", "http://localhost:8080"))
    parser.add_argument("--interval", type=float, default=float(os.getenv("SIM_INTERVAL_SECONDS", "15")))
    parser.add_argument("--once", action="store_true")
    parser.add_argument("--mqtt-host", default=os.getenv("MQTT_HOST", "localhost"))
    parser.add_argument("--mqtt-port", type=int, default=int(os.getenv("MQTT_PORT", "1883")))
    parser.add_argument("--mqtt", action="store_true", help="Publish MQTT telemetry as well as HTTP")
    parser.add_argument("--plant-code", default=os.getenv("PLANT_CODE", "RWP-01"))
    args = parser.parse_args()

    mqtt_client = None
    if args.mqtt:
        import paho.mqtt.client as mqtt
        mqtt_client = mqtt.Client(mqtt.CallbackAPIVersion.VERSION2)
        mqtt_client.connect(args.mqtt_host, args.mqtt_port, keepalive=30)
        mqtt_client.loop_start()

    running = True

    def stop(_signum, _frame):
        nonlocal running
        running = False

    signal.signal(signal.SIGINT, stop)
    signal.signal(signal.SIGTERM, stop)

    tick = 0
    while running:
        tick += 1
        for profile, config in PROFILES.items():
            body, recorded = payload(profile, config["secret"], tick)
            try:
                status, count = post_batch(args.backend, profile, config["secret"], body)
                print(f"{datetime.now(timezone.utc).isoformat()} {profile} HTTP {status} readings={count}", flush=True)
            except (urllib.error.URLError, TimeoutError, OSError) as exc:
                print(f"{datetime.now(timezone.utc).isoformat()} {profile} HTTP error: {exc}", file=sys.stderr, flush=True)
            if mqtt_client is not None:
                publish_mqtt(mqtt_client, args.plant_code, profile, config["secret"], body, recorded)
        if args.once:
            break
        time.sleep(max(1.0, args.interval))

    if mqtt_client is not None:
        mqtt_client.loop_stop()
        mqtt_client.disconnect()


if __name__ == "__main__":
    main()
