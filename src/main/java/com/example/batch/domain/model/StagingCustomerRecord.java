package com.example.batch.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StagingCustomerRecord(
    int lineNumber,
    String recordId,
    String customerCode,
    String name,
    BigDecimal amount,
    String status,
    LocalDateTime updatedAt,
    String rawRecord
) {
}
