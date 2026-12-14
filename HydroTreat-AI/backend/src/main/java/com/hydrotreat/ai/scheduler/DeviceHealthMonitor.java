package com.hydrotreat.ai.scheduler;

import com.hydrotreat.ai.domain.Alert;
import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.domain.DeviceEvent;
import com.hydrotreat.ai.domain.DomainEnums.DeviceStatus;
import com.hydrotreat.ai.domain.DomainEnums.Severity;
import com.hydrotreat.ai.repository.AlertRepository;
import com.hydrotreat.ai.repository.DeviceEventRepository;
import com.hydrotreat.ai.repository.DeviceRepository;
import com.hydrotreat.ai.websocket.TelemetryWebSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class DeviceHealthMonitor {

    private static final Logger log = LoggerFactory.getLogger(DeviceHealthMonitor.class);

    private final DeviceRepository devices;
    private final DeviceEventRepository events;
    private final AlertRepository alerts;
    private final TelemetryWebSocketHandler broadcaster;
    private final long offlineAfterSeconds;

    public DeviceHealthMonitor(DeviceRepository devices, DeviceEventRepository events, AlertRepository alerts,
                               TelemetryWebSocketHandler broadcaster,
                               @Value("${hydrotreat.ingestion.devices-offline-after-seconds}") long offlineAfterSeconds) {
        this.devices = devices;
        this.events = events;
        this.alerts = alerts;
        this.broadcaster = broadcaster;
        this.offlineAfterSeconds = offlineAfterSeconds;
    }

    @Scheduled(fixedDelayString = "${hydrotreat.ingestion.device-health-check-ms:60000}", initialDelay = 30000)
    @Transactional
    public void markStaleDevicesOffline() {
        Instant cutoff = Instant.now().minus(Duration.ofSeconds(offlineAfterSeconds));
        List<Device> online = devices.findByStatus(DeviceStatus.ONLINE);
        for (Device device : online) {
            if (device.getLastSeenAt() == null || device.getLastSeenAt().isBefore(cutoff)) {
                device.setStatus(DeviceStatus.OFFLINE);
                devices.save(device);
                events.save(new DeviceEvent(device, "DEVICE_OFFLINE", Severity.HIGH,
                        "No telemetry received for at least " + offlineAfterSeconds + " seconds",
                        Instant.now()));
                alerts.save(new Alert(device.getPlant(), "DEVICE_OFFLINE", Severity.HIGH,
                        "Device " + device.getName() + " (" + device.getDeviceKey() + ") is offline",
                        "DEVICE", device.getDeviceKey()));
                broadcaster.broadcast(Map.of("type", "device_status", "deviceId", device.getId(),
                        "deviceName", device.getName(), "status", "OFFLINE",
                        "lastSeenAt", device.getLastSeenAt() == null ? "" : device.getLastSeenAt().toString()));
                log.warn("Device {} marked offline (last seen {})", device.getDeviceKey(), device.getLastSeenAt());
            }
        }
    }
}
