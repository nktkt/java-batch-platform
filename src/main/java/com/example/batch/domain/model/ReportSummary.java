package com.example.batch.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public record ReportSummary(
    LocalDate businessDate,
    long receivedFileCount,
    long totalImportCount,
    long successCount,
    long skipCount,
    long errorCount,
    long dbInsertCount,
    long dbUpdateCount,
    Map<String, Long> statusCounts,
    BigDecimal amountTotal,
    Long jobExecutionId,
    LocalDateTime outputAt
) {
}
