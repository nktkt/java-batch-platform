package com.example.batch.service.impl;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.domain.entity.ReportHistoryEntity;
import com.example.batch.domain.model.ReportSummary;
import com.example.batch.infra.mail.ReportNotificationGateway;
import com.example.batch.infra.report.CsvReportExporter;
import com.example.batch.infra.report.ExcelReportExporter;
import com.example.batch.repository.ReportHistoryRepository;
import com.example.batch.service.ReportService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final JdbcTemplate jdbcTemplate;
    private final BatchPlatformProperties properties;
    private final CsvReportExporter csvReportExporter;
    private final ExcelReportExporter excelReportExporter;
    private final ReportHistoryRepository reportHistoryRepository;
    private final ObjectMapper objectMapper;
    private final ReportNotificationGateway reportNotificationGateway;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public ReportSummary aggregate(LocalDate businessDate, Long jobExecutionId) {
        Long receivedFileCount = jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
              FROM batch_file_history
             WHERE business_date = ?
            """, Long.class, businessDate);
        Map<String, Object> counts = jdbcTemplate.queryForMap("""
            SELECT COALESCE(SUM(total_record_count), 0) AS total_import_count,
                   COALESCE(SUM(valid_record_count), 0) AS success_count,
                   COALESCE(SUM(skip_record_count), 0) AS skip_count,
                   COALESCE(SUM(error_record_count), 0) AS error_count
              FROM batch_file_history
             WHERE business_date = ?
            """, businessDate);
        Map<String, Long> statusCounts = jdbcTemplate.query("""
            SELECT status, COUNT(*) AS cnt
              FROM customer_data
             WHERE deleted = false
             GROUP BY status
            """, rs -> {
            java.util.LinkedHashMap<String, Long> map = new java.util.LinkedHashMap<>();
            while (rs.next()) {
                map.put(rs.getString("status"), rs.getLong("cnt"));
            }
            return map;
        });
        Map<String, Object> upsertCounts = jdbcTemplate.queryForMap("""
            SELECT COALESCE(SUM(insert_count), 0) AS insert_count,
                   COALESCE(SUM(update_count), 0) AS update_count
              FROM batch_job_history
             WHERE business_date = ?
               AND job_name = 'customerUpsertJob'
            """, businessDate);
        BigDecimal amountTotal = jdbcTemplate.queryForObject("""
            SELECT COALESCE(SUM(amount), 0)
              FROM customer_data
             WHERE deleted = false
            """, BigDecimal.class);
        return new ReportSummary(
            businessDate,
            receivedFileCount == null ? 0 : receivedFileCount,
            toLong(counts.get("total_import_count")),
            toLong(counts.get("success_count")),
            toLong(counts.get("skip_count")),
            toLong(counts.get("error_count")),
            toLong(upsertCounts.get("insert_count")),
            toLong(upsertCounts.get("update_count")),
            statusCounts,
            amountTotal == null ? BigDecimal.ZERO : amountTotal,
            jobExecutionId,
            LocalDateTime.now(clock)
        );
    }

    @Override
    @Transactional
    public void output(LocalDate businessDate, Long jobExecutionId, String actorId) {
        ReportSummary summary = aggregate(businessDate, jobExecutionId);
        String timestamp = LocalDateTime.now(clock).format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String csvName = properties.getReport().getCsvPrefix() + "_" + businessDate + "_" + timestamp + ".csv";
        String excelName = properties.getReport().getExcelPrefix() + "_" + businessDate + "_" + timestamp + ".xlsx";
        Path outputDir = Path.of(properties.getDirectories().getReport());
        Path csvPath = csvReportExporter.export(outputDir, csvName, summary);
        Path excelPath = excelReportExporter.export(outputDir, excelName, summary);

        ReportHistoryEntity entity = new ReportHistoryEntity();
        entity.setBusinessDate(businessDate);
        entity.setSpringJobExecutionId(jobExecutionId);
        entity.setCsvFileName(csvName);
        entity.setExcelFileName(excelName);
        entity.setCsvFilePath(csvPath.toString());
        entity.setExcelFilePath(excelPath.toString());
        entity.setReportStatus("COMPLETED");
        entity.setSummaryJson(toJson(summary));
        entity.setOutputAt(LocalDateTime.now(clock));
        entity.setCreatedBy(actorId);
        entity.setUpdatedBy(actorId);
        reportHistoryRepository.save(entity);

        reportNotificationGateway.sendReport(List.of(csvPath, excelPath));
    }

    private long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private String toJson(ReportSummary summary) {
        try {
            return objectMapper.writeValueAsString(summary);
        } catch (JsonProcessingException ex) {
            return "{\"error\":\"report_summary_serialization_failed\"}";
        }
    }
}
