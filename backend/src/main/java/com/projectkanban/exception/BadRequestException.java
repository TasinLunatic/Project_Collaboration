package com.projectkanban.exception;

import org.springframework.http.HttpStatus;

/** 400 — invalid input or business-rule violation (e.g. mismatched passwords). */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
