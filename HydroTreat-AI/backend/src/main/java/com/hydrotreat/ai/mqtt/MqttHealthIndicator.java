package com.hydrotreat.ai.mqtt;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component("mqtt")
@ConditionalOnProperty(name = "hydrotreat.mqtt.enabled", havingValue = "true")
public class MqttHealthIndicator implements HealthIndicator {

    private final MqttIngestionService mqtt;

    public MqttHealthIndicator(MqttIngestionService mqtt) {
        this.mqtt = mqtt;
    }

    @Override
    public Health health() {
        Health.Builder builder = mqtt.isRunning() ? Health.up() : Health.down();
        if (mqtt.getLastError() != null) {
            builder.withDetail("lastError", mqtt.getLastError());
        }
        return builder.withDetail("integration", "Eclipse Paho MQTT").build();
    }
}
