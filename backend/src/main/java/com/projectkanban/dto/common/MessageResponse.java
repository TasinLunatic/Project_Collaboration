package com.projectkanban.dto.common;

/** Simple confirmation body for endpoints without a resource payload. */
public record MessageResponse(String message) {
}
