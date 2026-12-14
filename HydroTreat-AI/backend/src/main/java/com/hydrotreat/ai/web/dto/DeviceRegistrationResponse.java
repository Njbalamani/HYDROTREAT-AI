package com.hydrotreat.ai.web.dto;

public record DeviceRegistrationResponse(Long id, String deviceKey, String secret, String warning) {
}
