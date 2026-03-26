package com.example.batch.domain.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "record_error_history")
public class RecordErrorHistoryEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long fileHistoryId;
    private Long springJobExecutionId;
    private Integer lineNumber;
    private String fieldName;
    private String errorType;
    private String errorMessage;
    private String rawRecord;
    private boolean skipped;
}
