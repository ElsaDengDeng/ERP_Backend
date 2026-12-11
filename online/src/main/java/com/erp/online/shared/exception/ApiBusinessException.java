package com.erp.online.shared.exception;

import org.springframework.http.HttpStatus;

public class ApiBusinessException extends RuntimeException {

    private final HttpStatus status;

    public ApiBusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static ApiBusinessException notFound(String message) {
        return new ApiBusinessException(HttpStatus.NOT_FOUND, message);
    }

    public static ApiBusinessException conflict(String message) {
        return new ApiBusinessException(HttpStatus.CONFLICT, message);
    }
}