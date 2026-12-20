package com.projectkanban.exception;

import org.springframework.http.HttpStatus;

/**
 * 404 — resource does not exist OR must not be exposed to this user.
 * Using 404 for foreign resources avoids leaking information about other
 * users' projects (course requirement).
 */
public class NotFoundException extends ApiException {

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
