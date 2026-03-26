package com.example.batch.domain.entity;

import com.example.batch.domain.enums.CustomerStatus;
import com.example.batch.domain.enums.ProcessingStatus;
import com.example.batch.domain.enums.ValidationStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "customer_data_staging")
public class CustomerDataStagingEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long fileHistoryId;
    private Long springJobExecutionId;
    private int lineNumber;
    private String recordId;
    private String customerCode;
    private String name;
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private CustomerStatus status;

    private LocalDateTime sourceUpdatedAt;

    @Enumerated(EnumType.STRING)
    private ValidationStatus validationStatus;

    @Enumerated(EnumType.STRING)
    private ProcessingStatus processingStatus;

    private String rawRecord;
    private LocalDateTime processedAt;
}
