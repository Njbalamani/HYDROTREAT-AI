package com.hydrotreat.ai.web.dto;

import java.time.Instant;

public record DeviceDto(Long id, String deviceKey, String name, String firmware,
                        Object status, Instant lastSeenAt, Instant registeredAt, long sensorCount) {
}
