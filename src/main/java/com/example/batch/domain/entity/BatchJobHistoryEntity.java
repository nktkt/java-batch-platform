package com.example.batch.domain.entity;

import com.example.batch.domain.enums.JobExecutionResult;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "batch_job_history")
public class BatchJobHistoryEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long springJobExecutionId;
    private Long springJobInstanceId;
    private String jobName;
    private LocalDate businessDate;
    private String targetFileName;
    private String actorId;
    private String parametersJson;
    private String fileHash;
    private int inputRecordCount;
    private int successCount;
    private int skipCount;
    private int errorCount;
    private int insertCount;
    private int updateCount;
    private int noChangeCount;

    @Enumerated(EnumType.STRING)
    private JobExecutionResult executionStatus;

    private String resultCode;
    private String message;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private Long durationMillis;
}
