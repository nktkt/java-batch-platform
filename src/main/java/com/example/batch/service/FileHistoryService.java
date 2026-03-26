package com.example.batch.service;

import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.infra.csv.FileInspectionResult;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public interface FileHistoryService {

    BatchFileHistoryEntity registerProcessingFile(FileInspectionResult inspectionResult, LocalDate businessDate, String actorId);

    void markImported(Long fileHistoryId, int validCount, int errorCount, int skipCount, Path errorFilePath);

    void markArchived(Long fileHistoryId, Path archivePath);

    void markErrored(Long fileHistoryId, String message, Path errorPath);

    BatchFileHistoryEntity findRequired(Long fileHistoryId);

    BatchFileHistoryEntity findRequiredByFileName(String fileName);

    List<BatchFileHistoryEntity> findImportedForBusinessDate(LocalDate businessDate);
}
