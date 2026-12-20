package com.projectkanban.exception;

import org.springframework.http.HttpStatus;

/** 409 — duplicate registration, duplicate membership, etc. */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
