package com.example.batch.infra.db;

import com.example.batch.domain.enums.ProcessingStatus;
import com.example.batch.domain.enums.ValidationStatus;
import com.example.batch.domain.model.StagingCustomerRecord;
import java.sql.Timestamp;
import java.util.List;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class StagingJdbcRepository {

    private final DataSource dataSource;

    public void insert(Long fileHistoryId, Long jobExecutionId, String actorId, List<? extends StagingCustomerRecord> items) {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.batchUpdate("""
            INSERT INTO customer_data_staging
                (file_history_id, spring_job_execution_id, line_number, record_id, customer_code, name, amount, status,
                 source_updated_at, validation_status, processing_status, raw_record, created_at, created_by, updated_at, updated_by, version)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?, CURRENT_TIMESTAMP, ?, 0)
            """, items, items.size(), (ps, item) -> {
            ps.setLong(1, fileHistoryId);
            ps.setLong(2, jobExecutionId);
            ps.setInt(3, item.lineNumber());
            ps.setString(4, item.recordId());
            ps.setString(5, item.customerCode());
            ps.setString(6, item.name());
            ps.setBigDecimal(7, item.amount());
            ps.setString(8, item.status());
            ps.setTimestamp(9, Timestamp.valueOf(item.updatedAt()));
            ps.setString(10, ValidationStatus.VALID.name());
            ps.setString(11, ProcessingStatus.PENDING.name());
            ps.setString(12, item.rawRecord());
            ps.setString(13, actorId);
            ps.setString(14, actorId);
        });
    }

    public void markApplied(Long fileHistoryId, List<String> recordIds) {
        if (recordIds.isEmpty()) {
            return;
        }
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        String placeholders = String.join(",", recordIds.stream().map(value -> "?").toList());
        Object[] args = new Object[recordIds.size() + 1];
        args[0] = fileHistoryId;
        for (int index = 0; index < recordIds.size(); index++) {
            args[index + 1] = recordIds.get(index);
        }
        jdbcTemplate.update("UPDATE customer_data_staging SET processing_status = 'APPLIED', processed_at = CURRENT_TIMESTAMP WHERE file_history_id = ? AND record_id IN (" + placeholders + ")",
            args);
    }

    public void markSkipped(Long fileHistoryId, List<String> recordIds) {
        if (recordIds.isEmpty()) {
            return;
        }
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        String placeholders = String.join(",", recordIds.stream().map(value -> "?").toList());
        Object[] args = new Object[recordIds.size() + 1];
        args[0] = fileHistoryId;
        for (int index = 0; index < recordIds.size(); index++) {
            args[index + 1] = recordIds.get(index);
        }
        jdbcTemplate.update("UPDATE customer_data_staging SET processing_status = 'SKIPPED', processed_at = CURRENT_TIMESTAMP WHERE file_history_id = ? AND record_id IN (" + placeholders + ")",
            args);
    }
}
