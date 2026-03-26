package com.example.batch.domain.model;

import java.util.Arrays;

public record RawCsvRecord(
    int lineNumber,
    String[] columns
) {

    public String rawText() {
        return Arrays.toString(columns);
    }
}
