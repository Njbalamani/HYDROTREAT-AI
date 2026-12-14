package com.hydrotreat.ai.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.service.DeviceService;
import com.hydrotreat.ai.service.IngestionService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
@ConditionalOnProperty(name = "hydrotreat.mqtt.enabled", havingValue = "true")
public class MqttIngestionService {

    private static final Logger log = LoggerFactory.getLogger(MqttIngestionService.class);

    private final ObjectMapper objectMapper;
    private final DeviceService deviceService;
    private final IngestionService ingestionService;
    private final String brokerUrl;
    private final String clientId;
    private final String username;
    private final String password;
    private final String topicFilter;
    private final int qos;

    private MqttAsyncClient client;
    private volatile boolean running = false;
    private volatile String lastError;

    public MqttIngestionService(ObjectMapper objectMapper, DeviceService deviceService,
                                IngestionService ingestionService,
                                @Value("${hydrotreat.mqtt.broker-url}") String brokerUrl,
                                @Value("${hydrotreat.mqtt.client-id}") String clientId,
                                @Value("${hydrotreat.mqtt.username}") String username,
                                @Value("${hydrotreat.mqtt.password}") String password,
                                @Value("${hydrotreat.mqtt.topic-filter}") String topicFilter,
                                @Value("${hydrotreat.mqtt.qos}") int qos) {
        this.objectMapper = objectMapper;
        this.deviceService = deviceService;
        this.ingestionService = ingestionService;
        this.brokerUrl = brokerUrl;
        this.clientId = clientId;
        this.username = username;
        this.password = password;
        this.topicFilter = topicFilter;
        this.qos = qos;
    }

    @PostConstruct
    public void start() {
        try {
            client = new MqttAsyncClient(brokerUrl, clientId + "-" + System.currentTimeMillis(), new MemoryPersistence());
            client.setCallback(new MqttCallbackExtended() {
                @Override
                public void connectComplete(boolean reconnect, String serverURI) {
                    running = true;
                    lastError = null;
                    log.info("MQTT connected to {} (reconnect={})", serverURI, reconnect);
                    try {
                        client.subscribe(topicFilter, qos);
                        log.info("Subscribed to MQTT topic filter {}", topicFilter);
                    } catch (MqttException e) {
                        log.error("Failed to subscribe to {}", topicFilter, e);
                    }
                }

                @Override
                public void connectionLost(Throwable cause) {
                    running = false;
                    lastError = cause == null ? "connection lost" : cause.getMessage();
                    log.warn("MQTT connection lost: {}", lastError);
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    handle(topic, message);
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                }
            });
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);
            options.setConnectionTimeout(10);
            options.setKeepAliveInterval(30);
            options.setMaxInflight(100);
            if (username != null && !username.isBlank()) {
                options.setUserName(username);
                options.setPassword(password.toCharArray());
            }
            client.connect(options).waitForCompletion(15000);
        } catch (Exception ex) {
            running = false;
            lastError = ex.getMessage();
            log.warn("MQTT ingestion did not start (broker {}): {}. HTTP ingestion remains available.",
                    brokerUrl, ex.getMessage());
        }
    }

    private void handle(String topic, MqttMessage message) {
        String payload = new String(message.getPayload(), StandardCharsets.UTF_8);
        try {
            TelemetryMessage telemetry = objectMapper.readValue(payload, TelemetryMessage.class);
            if (telemetry.deviceKey() == null || telemetry.deviceSecret() == null) {
                throw new IllegalArgumentException("deviceKey and deviceSecret are required in MQTT payload");
            }
            Device device = deviceService.authenticate(telemetry.deviceKey(), telemetry.deviceSecret());
            ingestionService.ingest(device, telemetry.sensorTag(), telemetry.recordedAt(), telemetry.value(),
                    telemetry.qualityFlag(), telemetry.synthetic(), "MQTT");
            log.debug("MQTT reading accepted from topic {}", topic);
        } catch (Exception ex) {
            lastError = ex.getMessage();
            log.warn("MQTT message rejected on {}: {}", topic, ex.getMessage());
        }
    }

    @PreDestroy
    public void stop() {
        running = false;
        if (client != null) {
            try {
                if (client.isConnected()) {
                    client.disconnect().waitForCompletion(5000);
                }
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    public boolean isRunning() {
        return running;
    }

    public String getLastError() {
        return lastError;
    }
}
