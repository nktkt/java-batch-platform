package com.example.batch.infra;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.exception.ValidationException;
import com.example.batch.infra.csv.CsvFileInspector;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvFileInspectorTest {

    @TempDir
    Path tempDir;

    private CsvFileInspector inspector;

    @BeforeEach
    void setUp() {
        BatchPlatformProperties properties = new BatchPlatformProperties();
        properties.getCsv().setFilePattern("^CUST_UPDATE_\\d{14}\\.csv$");
        properties.getCsv().setCharset("UTF-8");
        properties.getCsv().setExpectedHeader(List.of("record_id", "customer_code", "name", "amount", "status", "updated_at"));
        properties.getCsv().setMaxRecordCount(100);
        inspector = new CsvFileInspector(properties, Clock.fixed(Instant.parse("2026-03-26T00:00:00Z"), ZoneId.of("Asia/Tokyo")));
    }

    @Test
    void inspect_shouldParseValidFile() throws Exception {
        Path file = tempDir.resolve("CUST_UPDATE_20260326010101.csv");
        Files.writeString(file, """
            record_id,customer_code,name,amount,status,updated_at
            r1,C001,Alice,100.00,ACTIVE,2026-03-26T10:15:30
            r2,C002,Bob,200.50,HOLD,2026-03-26T11:00:00
            """, StandardCharsets.UTF_8);

        var result = inspector.inspect(file);

        assertEquals(2, result.recordCount());
        assertTrue(result.headerValid());
        assertEquals("CUST_UPDATE_20260326010101.csv", result.fileName());
    }

    @Test
    void validateFileName_shouldRejectUnexpectedName() {
        assertThrows(ValidationException.class, () -> inspector.validateFileName("invalid.csv"));
    }
}
