package com.hydrotreat.ai.mqtt;

import java.time.Instant;

public record TelemetryMessage(
        String sensorTag,
        Instant recordedAt,
        Double value,
        String deviceKey,
        String deviceSecret,
        Boolean synthetic,
        String qualityFlag) {
}
