package com.hydrotreat.ai.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.put(error.getField(), error.getDefaultMessage());
        }
        return body(HttpStatus.BAD_REQUEST, "validation_failed", "Request validation failed", req, Map.of("fields", fields));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, Object>> notFound(NoSuchElementException ex, HttpServletRequest req) {
        return body(HttpStatus.NOT_FOUND, "not_found", ex.getMessage(), req, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException ex, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, "invalid_request", ex.getMessage(), req, null);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> conflict(IllegalStateException ex, HttpServletRequest req) {
        return body(HttpStatus.CONFLICT, "invalid_state", ex.getMessage(), req, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        return body(HttpStatus.CONFLICT, "data_integrity_violation",
                "The operation violates a database constraint (duplicate or missing reference).", req, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> denied(AccessDeniedException ex, HttpServletRequest req) {
        return body(HttpStatus.FORBIDDEN, "forbidden", "Role is not permitted to perform this action", req, null);
    }

    @ExceptionHandler(com.hydrotreat.ai.service.AiClient.AiUnavailableException.class)
    public ResponseEntity<Map<String, Object>> aiUnavailable(
            com.hydrotreat.ai.service.AiClient.AiUnavailableException ex, HttpServletRequest req) {
        return body(HttpStatus.SERVICE_UNAVAILABLE, "ai_service_unavailable",
                ex.getMessage() + ". No prediction was generated or stored.", req, null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> status(ResponseStatusException ex, HttpServletRequest req) {
        return body(HttpStatus.valueOf(ex.getStatusCode().value()), "request_failed",
                ex.getReason() == null ? ex.getMessage() : ex.getReason(), req, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> unexpected(Exception ex, HttpServletRequest req) {
        log.error("Unhandled API error on {}", req.getRequestURI(), ex);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error",
                "An unexpected error occurred. Reference the server logs.", req, null);
    }

    private ResponseEntity<Map<String, Object>> body(HttpStatus status, String error, String message,
                                                     HttpServletRequest req, Map<String, Object> details) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("timestamp", Instant.now());
        payload.put("status", status.value());
        payload.put("error", error);
        payload.put("message", message);
        payload.put("path", req.getRequestURI());
        if (details != null) {
            payload.putAll(details);
        }
        return ResponseEntity.status(status).body(payload);
    }
}
