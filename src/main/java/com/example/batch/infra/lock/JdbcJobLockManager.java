package com.example.batch.infra.lock;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.exception.LockAcquisitionException;
import com.example.batch.domain.enums.LockStatus;
import com.example.batch.service.LockService;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class JdbcJobLockManager implements LockService {

    private final JdbcTemplate jdbcTemplate;
    private final BatchPlatformProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public Long acquire(String jobName, LocalDate businessDate, String targetFileName, Long springJobExecutionId, String actorId) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime expiresAt = now.plusSeconds(properties.getProcessing().getLockTimeoutSeconds());
        String keyFileName = targetFileName == null ? "" : targetFileName;

        LockRow existing = jdbcTemplate.query("""
            SELECT id, lock_status, lock_expires_at
              FROM job_execution_lock
             WHERE job_name = ?
               AND business_date = ?
               AND COALESCE(target_file_name, '') = ?
             FOR UPDATE
            """, rs -> rs.next() ? new LockRow(rs.getLong("id"), rs.getString("lock_status"),
                rs.getTimestamp("lock_expires_at").toLocalDateTime()) : null, jobName, businessDate, keyFileName);

        if (existing == null) {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("""
                    INSERT INTO job_execution_lock
                        (job_name, business_date, target_file_name, lock_owner, spring_job_execution_id, lock_status,
                         locked_at, lock_expires_at, created_at, created_by, updated_at, updated_by, version)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?, CURRENT_TIMESTAMP, ?, 0)
                    """, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, jobName);
                ps.setObject(2, businessDate);
                ps.setString(3, targetFileName);
                ps.setString(4, actorId);
                ps.setLong(5, springJobExecutionId);
                ps.setString(6, LockStatus.LOCKED.name());
                ps.setTimestamp(7, Timestamp.valueOf(now));
                ps.setTimestamp(8, Timestamp.valueOf(expiresAt));
                ps.setString(9, actorId);
                ps.setString(10, actorId);
                return ps;
            }, keyHolder);
            return keyHolder.getKey().longValue();
        }

        if (LockStatus.LOCKED.name().equals(existing.lockStatus()) && existing.lockExpiresAt().isAfter(now)) {
            throw new LockAcquisitionException("同一ジョブの実行ロック取得に失敗しました。jobName=" + jobName + ", businessDate=" + businessDate
                + ", targetFile=" + targetFileName);
        }

        jdbcTemplate.update("""
            UPDATE job_execution_lock
               SET lock_owner = ?, spring_job_execution_id = ?, lock_status = ?, locked_at = ?, lock_expires_at = ?,
                   released_at = NULL, updated_at = CURRENT_TIMESTAMP, updated_by = ?, version = version + 1
             WHERE id = ?
            """, actorId, springJobExecutionId, LockStatus.LOCKED.name(), Timestamp.valueOf(now),
            Timestamp.valueOf(expiresAt), actorId, existing.id());
        return existing.id();
    }

    @Override
    @Transactional
    public void release(Long lockId, String message) {
        jdbcTemplate.update("""
            UPDATE job_execution_lock
               SET lock_status = ?, released_at = CURRENT_TIMESTAMP, message = ?, updated_at = CURRENT_TIMESTAMP, updated_by = updated_by, version = version + 1
             WHERE id = ?
            """, LockStatus.RELEASED.name(), message, lockId);
    }

    private record LockRow(Long id, String lockStatus, LocalDateTime lockExpiresAt) {
    }
}
