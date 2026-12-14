package com.hydrotreat.ai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.Map;

@Component
public class AiClient {

    private final RestClient client;

    public AiClient(@Value("${hydrotreat.ai.base-url}") String baseUrl,
                    @Value("${hydrotreat.ai.timeout-seconds}") int timeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(Math.min(timeoutSeconds, 10)));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> predict(String type, Map<String, Object> request) {
        try {
            return client.post()
                    .uri("/v1/predict/{type}", type)
                    .body(request)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientResponseException ex) {
            throw new AiUnavailableException("AI service rejected the request (HTTP " + ex.getStatusCode().value() + ")",
                    ex.getStatusCode().value());
        } catch (ResourceAccessException ex) {
            throw new AiUnavailableException("AI service is unreachable: " + ex.getMessage(), 503);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> models() {
        try {
            return client.get().uri("/v1/models").retrieve().body(Map.class);
        } catch (Exception ex) {
            throw new AiUnavailableException("AI model metadata unavailable: " + ex.getMessage(), 503);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> health() {
        try {
            return client.get().uri("/health").retrieve().body(Map.class);
        } catch (Exception ex) {
            throw new AiUnavailableException("AI service health check failed", 503);
        }
    }

    public static class AiUnavailableException extends RuntimeException {
        private final int status;

        public AiUnavailableException(String message, int status) {
            super(message);
            this.status = status;
        }

        public int getStatus() {
            return status;
        }
    }
}
