package com.hydrotreat.ai.service;

import com.hydrotreat.ai.domain.Device;
import com.hydrotreat.ai.domain.DomainEnums.DeviceStatus;
import com.hydrotreat.ai.domain.TreatmentPlant;
import com.hydrotreat.ai.repository.DeviceRepository;
import com.hydrotreat.ai.repository.TreatmentPlantRepository;
import com.hydrotreat.ai.repository.SensorRepository;
import com.hydrotreat.ai.web.dto.DeviceDto;
import com.hydrotreat.ai.web.dto.DeviceRegistrationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

@Service
public class DeviceService {

    private final DeviceRepository devices;
    private final TreatmentPlantRepository plants;
    private final SensorRepository sensors;
    private final SecureRandom random = new SecureRandom();

    public DeviceService(DeviceRepository devices, TreatmentPlantRepository plants, SensorRepository sensors) {
        this.devices = devices;
        this.plants = plants;
        this.sensors = sensors;
    }

    public static String hashSecret(String secret) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    @Transactional(readOnly = true)
    public Device authenticate(String deviceKey, String presentedSecret) {
        return devices.findByDeviceKey(deviceKey)
                .filter(d -> d.getStatus() != DeviceStatus.DECOMMISSIONED)
                .filter(d -> MessageDigest.isEqual(
                        d.getSecretHash().getBytes(StandardCharsets.UTF_8),
                        hashSecret(presentedSecret).getBytes(StandardCharsets.UTF_8)))
                .filter(d -> d.getStatus() != DeviceStatus.DECOMMISSIONED)
                .orElseThrow(() -> new DeviceAuthenticationException("Invalid device credentials"));
    }

    @Transactional
    public void touch(Device device, Instant seenAt) {
        device.setLastSeenAt(seenAt);
        device.setStatus(DeviceStatus.ONLINE);
        devices.save(device);
    }

    @Transactional
    public DeviceRegistrationResponse register(Long plantId, String name, String firmware) {
        TreatmentPlant plant = plants.findById(plantId)
                .orElseThrow(() -> new IllegalArgumentException("Plant not found"));
        String deviceKey = "htk_" + randomHex(8);
        String secret = "hts_" + randomHex(24);
        Device device = new Device();
        device.setPlant(plant);
        device.setDeviceKey(deviceKey);
        device.setName(name);
        device.setFirmware(firmware);
        device.setSecretHash(hashSecret(secret));
        device.setStatus(DeviceStatus.OFFLINE);
        device.setRegisteredAt(Instant.now());
        Device saved = devices.save(device);
        return new DeviceRegistrationResponse(saved.getId(), saved.getDeviceKey(), secret,
                "Store this secret now. Only a hash is persisted and it cannot be retrieved again.");
    }

    @Transactional(readOnly = true)
    public List<DeviceDto> listForPlant(Long plantId) {
        return devices.findByPlantIdOrderByNameAsc(plantId).stream()
                .map(d -> new DeviceDto(d.getId(), d.getDeviceKey(), d.getName(), d.getFirmware(),
                        d.getStatus(), d.getLastSeenAt(), d.getRegisteredAt(),
                        sensors.countByDeviceId(d.getId())))
                .toList();
    }

    private String randomHex(int bytes) {
        byte[] buf = new byte[bytes];
        random.nextBytes(buf);
        return HexFormat.of().formatHex(buf);
    }

    public static class DeviceAuthenticationException extends RuntimeException {
        public DeviceAuthenticationException(String message) {
            super(message);
        }
    }
}
