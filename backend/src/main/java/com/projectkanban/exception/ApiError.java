package com.projectkanban.exception;

import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.Map;

/**
 * The single JSON error shape returned by every failing endpoint:
 * { "timestamp", "status", "error", "message", "path", "fieldErrors" }.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {

    public static ApiError of(HttpStatus status, String message, String path) {
        return new ApiError(Instant.now(), status.value(), status.getReasonPhrase(),
                message, path, Map.of());
    }

    public static ApiError of(HttpStatus status, String message, String path,
                              Map<String, String> fieldErrors) {
        return new ApiError(Instant.now(), status.value(), status.getReasonPhrase(),
                message, path, fieldErrors);
    }
}
