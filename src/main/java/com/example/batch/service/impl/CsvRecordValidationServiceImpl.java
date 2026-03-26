package com.example.batch.service.impl;

import com.example.batch.domain.model.CsvCustomerRecord;
import com.example.batch.domain.model.RawCsvRecord;
import com.example.batch.domain.model.StagingCustomerRecord;
import com.example.batch.service.CsvRecordValidationService;
import com.example.batch.common.exception.RecordValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CsvRecordValidationServiceImpl implements CsvRecordValidationService {

    private final Validator validator;

    @Override
    public StagingCustomerRecord validateAndMap(RawCsvRecord rawCsvRecord) {
        String[] columns = rawCsvRecord.columns();
        if (columns.length != 6) {
            throw new RecordValidationException("カラム数が不正です。", rawCsvRecord.lineNumber(), "ALL", rawCsvRecord.rawText());
        }
        CsvCustomerRecord record = new CsvCustomerRecord(
            trim(columns[0]),
            trim(columns[1]),
            trim(columns[2]),
            parseAmount(columns[3], rawCsvRecord),
            trim(columns[4]),
            parseDateTime(columns[5], rawCsvRecord)
        );
        validateBean(record, rawCsvRecord);
        if (record.updatedAt().isAfter(LocalDateTime.now().plusDays(1))) {
            throw new RecordValidationException("updated_at が許容未来日を超過しています。", rawCsvRecord.lineNumber(), "updated_at", rawCsvRecord.rawText());
        }
        return new StagingCustomerRecord(
            rawCsvRecord.lineNumber(),
            record.recordId(),
            record.customerCode(),
            record.name(),
            record.amount(),
            record.status(),
            record.updatedAt(),
            rawCsvRecord.rawText()
        );
    }

    private void validateBean(CsvCustomerRecord record, RawCsvRecord rawCsvRecord) {
        Set<ConstraintViolation<CsvCustomerRecord>> violations = validator.validate(record);
        if (!violations.isEmpty()) {
            ConstraintViolation<CsvCustomerRecord> violation = violations.iterator().next();
            throw new RecordValidationException(violation.getMessage(), rawCsvRecord.lineNumber(),
                violation.getPropertyPath().toString(), rawCsvRecord.rawText());
        }
    }

    private BigDecimal parseAmount(String value, RawCsvRecord rawCsvRecord) {
        try {
            return new BigDecimal(trim(value));
        } catch (NumberFormatException ex) {
            throw new RecordValidationException("amount は数値である必要があります。", rawCsvRecord.lineNumber(), "amount", rawCsvRecord.rawText());
        }
    }

    private LocalDateTime parseDateTime(String value, RawCsvRecord rawCsvRecord) {
        try {
            return LocalDateTime.parse(trim(value));
        } catch (DateTimeParseException ex) {
            throw new RecordValidationException("updated_at の日付形式が不正です。", rawCsvRecord.lineNumber(), "updated_at", rawCsvRecord.rawText());
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
