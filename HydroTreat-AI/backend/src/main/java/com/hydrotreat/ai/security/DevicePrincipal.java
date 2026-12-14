package com.hydrotreat.ai.security;

import com.hydrotreat.ai.domain.Device;

public record DevicePrincipal(Long deviceId, String deviceKey, String name, Long plantId) {

    public static DevicePrincipal from(Device device) {
        return new DevicePrincipal(device.getId(), device.getDeviceKey(), device.getName(),
                device.getPlant().getId());
    }
}
