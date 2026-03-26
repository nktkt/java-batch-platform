package com.example.batch.domain.entity;

import jakarta.persistence.Entity;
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
@Table(name = "report_history")
public class ReportHistoryEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate businessDate;
    private Long springJobExecutionId;
    private String csvFileName;
    private String excelFileName;
    private String csvFilePath;
    private String excelFilePath;
    private String reportStatus;
    private String summaryJson;
    private LocalDateTime outputAt;
}
