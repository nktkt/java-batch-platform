package com.example.batch.domain.entity;

import com.example.batch.domain.enums.FileProcessStatus;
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
@Table(name = "batch_file_history")
public class BatchFileHistoryEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate businessDate;
    private String fileName;
    private String fileHash;
    private long fileSize;
    private int totalRecordCount;
    private int validRecordCount;
    private int errorRecordCount;
    private int skipRecordCount;
    private boolean headerValid;
    private LocalDateTime receivedAt;
    private LocalDateTime processingStartedAt;
    private LocalDateTime processingEndedAt;

    @Enumerated(EnumType.STRING)
    private FileProcessStatus status;

    private String sourcePath;
    private String archivePath;
    private String errorPath;
    private String errorFilePath;
    private String actorId;
}
