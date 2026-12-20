package com.projectkanban.exception;

import org.springframework.http.HttpStatus;

/** 401 — authentication failed (e.g. wrong login credentials). */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
