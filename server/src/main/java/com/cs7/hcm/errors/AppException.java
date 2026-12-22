package com.cs7.hcm.errors;

import org.springframework.http.HttpStatus;

/** An expected error: answered with the given status and the code's localized message. */
public class AppException extends RuntimeException {

    private final HttpStatus status;
    private final ErrorCode code;

    public AppException(HttpStatus status, ErrorCode code) {
        super(code.message());
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    public ErrorCode code() {
        return code;
    }
}
