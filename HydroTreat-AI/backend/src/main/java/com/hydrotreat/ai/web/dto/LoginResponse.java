package com.hydrotreat.ai.web.dto;

public record LoginResponse(String token, String tokenType, long expiresInSeconds, UserInfo user) {
}
