package com.example.batch.common.exception;

public class RetryableSystemException extends BatchPlatformException {

    public RetryableSystemException(String message) {
        super(message);
    }

    public RetryableSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
