package com.example.batch.infra.db;

import com.example.batch.common.exception.FatalSystemException;
import com.example.batch.common.exception.RetryableSystemException;
import com.example.batch.domain.entity.CustomerDataEntity;
import com.example.batch.domain.enums.CustomerStatus;
import com.example.batch.domain.model.StagingCustomerRecord;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CustomerDataJdbcRepository {

    private final DataSource dataSource;

    public Map<String, CustomerDataEntity> findExistingByCustomerCodes(Collection<String> customerCodes) {
        if (customerCodes.isEmpty()) {
            return Map.of();
        }
        NamedParameterJdbcTemplate template = new NamedParameterJdbcTemplate(dataSource);
        String sql = """
            SELECT id, customer_code, name, amount, status, source_record_id, source_updated_at, last_file_history_id, deleted, version
              FROM customer_data
             WHERE customer_code IN (:customerCodes)
               AND deleted = false
            """;
        MapSqlParameterSource params = new MapSqlParameterSource("customerCodes", customerCodes);
        return template.query(sql, params, rs -> {
            Map<String, CustomerDataEntity> result = new HashMap<>();
            while (rs.next()) {
                CustomerDataEntity entity = mapCustomer(rs);
                result.put(entity.getCustomerCode(), entity);
            }
            return result;
        });
    }

    public UpsertResult upsert(List<StagingCustomerRecord> items, Long fileHistoryId, String actorId) {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Map<String, CustomerDataEntity> existing = findExistingByCustomerCodes(items.stream().map(StagingCustomerRecord::customerCode).toList());

        List<Object[]> inserts = new ArrayList<>();
        List<Object[]> updates = new ArrayList<>();
        List<String> noChangeRecordIds = new ArrayList<>();

        for (StagingCustomerRecord item : items) {
            CustomerDataEntity current = existing.get(item.customerCode());
            if (current == null) {
                inserts.add(new Object[]{
                    item.customerCode(), item.name(), item.amount(), item.status(), item.recordId(),
                    Timestamp.valueOf(item.updatedAt()), fileHistoryId, actorId, actorId
                });
                continue;
            }
            if (isSame(current, item)) {
                noChangeRecordIds.add(item.recordId());
                continue;
            }
            updates.add(new Object[]{
                item.name(), item.amount(), item.status(), item.recordId(), Timestamp.valueOf(item.updatedAt()),
                fileHistoryId, actorId, current.getVersion(), item.customerCode()
            });
        }

        if (!inserts.isEmpty()) {
            jdbcTemplate.batchUpdate("""
                INSERT INTO customer_data
                    (customer_code, name, amount, status, source_record_id, source_updated_at, last_file_history_id,
                     created_at, created_by, updated_at, updated_by, version, deleted)
                VALUES (?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?, CURRENT_TIMESTAMP, ?, 0, false)
                """, inserts);
        }
        if (!updates.isEmpty()) {
            int[] results = jdbcTemplate.batchUpdate("""
                UPDATE customer_data
                   SET name = ?, amount = ?, status = ?, source_record_id = ?, source_updated_at = ?,
                       last_file_history_id = ?, updated_at = CURRENT_TIMESTAMP, updated_by = ?, version = version + 1
                 WHERE version = ?
                   AND customer_code = ?
                """, updates);
            for (int result : results) {
                if (result != 1) {
                    throw new RetryableSystemException("顧客データ更新時に楽観ロック競合が発生しました。");
                }
            }
        }

        return new UpsertResult(inserts.size(), updates.size(), noChangeRecordIds.size(), noChangeRecordIds);
    }

    private boolean isSame(CustomerDataEntity current, StagingCustomerRecord item) {
        return safeEquals(current.getName(), item.name())
            && safeEquals(current.getAmount(), item.amount())
            && current.getStatus() == CustomerStatus.valueOf(item.status())
            && safeEquals(current.getSourceUpdatedAt(), item.updatedAt())
            && safeEquals(current.getSourceRecordId(), item.recordId());
    }

    private boolean safeEquals(Object left, Object right) {
        return left == null ? right == null : left.equals(right);
    }

    private CustomerDataEntity mapCustomer(ResultSet rs) throws SQLException {
        try {
            CustomerDataEntity entity = new CustomerDataEntity();
            entity.setId(rs.getLong("id"));
            entity.setCustomerCode(rs.getString("customer_code"));
            entity.setName(rs.getString("name"));
            entity.setAmount(rs.getBigDecimal("amount"));
            entity.setStatus(CustomerStatus.valueOf(rs.getString("status")));
            entity.setSourceRecordId(rs.getString("source_record_id"));
            entity.setSourceUpdatedAt(rs.getTimestamp("source_updated_at").toLocalDateTime());
            entity.setLastFileHistoryId(rs.getLong("last_file_history_id"));
            entity.setDeleted(rs.getBoolean("deleted"));
            entity.setVersion(rs.getLong("version"));
            return entity;
        } catch (Exception ex) {
            throw new FatalSystemException("顧客データマッピングに失敗しました。", ex);
        }
    }

    @Getter
    public static class UpsertResult {
        private final int insertCount;
        private final int updateCount;
        private final int noChangeCount;
        private final List<String> noChangeRecordIds;

        public UpsertResult(int insertCount, int updateCount, int noChangeCount, List<String> noChangeRecordIds) {
            this.insertCount = insertCount;
            this.updateCount = updateCount;
            this.noChangeCount = noChangeCount;
            this.noChangeRecordIds = noChangeRecordIds;
        }
    }
}
