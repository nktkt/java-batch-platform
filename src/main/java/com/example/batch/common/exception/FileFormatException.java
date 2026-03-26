package com.example.batch.common.exception;

public class FileFormatException extends ValidationException {

    public FileFormatException(String message) {
        super(message);
    }

    public FileFormatException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}
