package com.example.batch.common.exception;

import lombok.Getter;

@Getter
public class RecordValidationException extends ValidationException {

    private final Integer lineNumber;
    private final String fieldName;
    private final String rawRecord;

    public RecordValidationException(String message, Integer lineNumber, String fieldName, String rawRecord) {
        super(message);
        this.lineNumber = lineNumber;
        this.fieldName = fieldName;
        this.rawRecord = rawRecord;
    }
}
