package org.serwin.auth_server.exception;


import org.springframework.http.HttpStatus;

public class BillingException extends RuntimeException {
    private final HttpStatus status;

    public BillingException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
