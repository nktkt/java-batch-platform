package com.example.batch.domain.entity;

import com.example.batch.domain.enums.JobExecutionResult;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "batch_step_history")
public class BatchStepHistoryEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_job_history_id")
    private BatchJobHistoryEntity batchJobHistory;

    private Long springStepExecutionId;
    private String stepName;
    private int readCount;
    private int writeCount;
    private int skipCount;
    private int commitCount;
    private int rollbackCount;
    private int filterCount;

    @Enumerated(EnumType.STRING)
    private JobExecutionResult executionStatus;

    private String exitCode;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private Long durationMillis;
    private String message;
}
