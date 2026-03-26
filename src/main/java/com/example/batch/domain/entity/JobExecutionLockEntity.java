package com.example.batch.domain.entity;

import com.example.batch.domain.enums.LockStatus;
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
@Table(name = "job_execution_lock")
public class JobExecutionLockEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String jobName;
    private LocalDate businessDate;
    private String targetFileName;
    private String lockOwner;
    private Long springJobExecutionId;

    @Enumerated(EnumType.STRING)
    private LockStatus lockStatus;

    private LocalDateTime lockedAt;
    private LocalDateTime lockExpiresAt;
    private LocalDateTime releasedAt;
    private String message;
}
