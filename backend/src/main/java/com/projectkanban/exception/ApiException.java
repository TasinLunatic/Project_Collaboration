package com.projectkanban.exception;

import org.springframework.http.HttpStatus;

/** Base class for all business exceptions mapped to a specific HTTP status. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
