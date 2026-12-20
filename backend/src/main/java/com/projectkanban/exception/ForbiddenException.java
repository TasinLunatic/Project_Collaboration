package com.projectkanban.exception;

import org.springframework.http.HttpStatus;

/** 403 — authenticated, but the user's project role does not allow the action. */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
