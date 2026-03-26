package com.example.batch.service;

import com.example.batch.common.exception.RecordValidationException;
import com.example.batch.domain.model.RawCsvRecord;
import com.example.batch.service.impl.CsvRecordValidationServiceImpl;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CsvRecordValidationServiceTest {

    private CsvRecordValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new CsvRecordValidationServiceImpl(Validation.buildDefaultValidatorFactory().getValidator());
    }

    @Test
    void validateAndMap_shouldConvertValidRecord() {
        RawCsvRecord raw = new RawCsvRecord(2, new String[]{"r1", "C001", "Alice", "100.25", "ACTIVE", "2026-03-26T10:30:00"});

        var mapped = validationService.validateAndMap(raw);

        assertEquals("r1", mapped.recordId());
        assertEquals("C001", mapped.customerCode());
    }

    @Test
    void validateAndMap_shouldRejectInvalidAmount() {
        RawCsvRecord raw = new RawCsvRecord(2, new String[]{"r1", "C001", "Alice", "ABC", "ACTIVE", "2026-03-26T10:30:00"});

        assertThrows(RecordValidationException.class, () -> validationService.validateAndMap(raw));
    }
}
