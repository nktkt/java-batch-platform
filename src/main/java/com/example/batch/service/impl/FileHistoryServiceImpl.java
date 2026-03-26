package com.example.batch.service.impl;

import com.example.batch.common.exception.DuplicateFileException;
import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.domain.enums.FileProcessStatus;
import com.example.batch.infra.csv.FileInspectionResult;
import com.example.batch.repository.BatchFileHistoryRepository;
import com.example.batch.service.FileHistoryService;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FileHistoryServiceImpl implements FileHistoryService {

    private final BatchFileHistoryRepository repository;
    private final Clock clock;

    @Override
    @Transactional
    public BatchFileHistoryEntity registerProcessingFile(FileInspectionResult inspectionResult, LocalDate businessDate, String actorId) {
        repository.findByFileHash(inspectionResult.fileHash()).ifPresent(existing -> {
            throw new DuplicateFileException("同一ハッシュのファイルは再取込できません。fileHash=" + inspectionResult.fileHash());
        });
        repository.findByFileName(inspectionResult.fileName()).ifPresent(existing -> {
            throw new DuplicateFileException("同一ファイル名のファイルは再取込できません。fileName=" + inspectionResult.fileName());
        });

        BatchFileHistoryEntity entity = new BatchFileHistoryEntity();
        entity.setBusinessDate(businessDate);
        entity.setFileName(inspectionResult.fileName());
        entity.setFileHash(inspectionResult.fileHash());
        entity.setFileSize(inspectionResult.fileSize());
        entity.setTotalRecordCount((int) inspectionResult.recordCount());
        entity.setHeaderValid(inspectionResult.headerValid());
        entity.setReceivedAt(inspectionResult.receivedAt());
        entity.setProcessingStartedAt(LocalDateTime.now(clock));
        entity.setStatus(FileProcessStatus.PROCESSING);
        entity.setSourcePath(inspectionResult.path().toString());
        entity.setActorId(actorId);
        entity.setCreatedBy(actorId);
        entity.setUpdatedBy(actorId);
        return repository.save(entity);
    }

    @Override
    @Transactional
    public void markImported(Long fileHistoryId, int validCount, int errorCount, int skipCount, Path errorFilePath) {
        BatchFileHistoryEntity entity = findRequired(fileHistoryId);
        entity.setValidRecordCount(validCount);
        entity.setErrorRecordCount(errorCount);
        entity.setSkipRecordCount(skipCount);
        entity.setStatus(FileProcessStatus.IMPORTED);
        entity.setErrorFilePath(errorFilePath == null ? null : errorFilePath.toString());
        entity.setProcessingEndedAt(LocalDateTime.now(clock));
        repository.save(entity);
    }

    @Override
    @Transactional
    public void markArchived(Long fileHistoryId, Path archivePath) {
        BatchFileHistoryEntity entity = findRequired(fileHistoryId);
        entity.setArchivePath(archivePath.toString());
        entity.setStatus(FileProcessStatus.ARCHIVED);
        repository.save(entity);
    }

    @Override
    @Transactional
    public void markErrored(Long fileHistoryId, String message, Path errorPath) {
        BatchFileHistoryEntity entity = findRequired(fileHistoryId);
        entity.setErrorPath(errorPath == null ? message : errorPath.toString());
        entity.setStatus(FileProcessStatus.ERROR);
        entity.setProcessingEndedAt(LocalDateTime.now(clock));
        repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public BatchFileHistoryEntity findRequired(Long fileHistoryId) {
        return repository.findById(fileHistoryId)
            .orElseThrow(() -> new IllegalArgumentException("batch_file_history が存在しません。id=" + fileHistoryId));
    }

    @Override
    @Transactional(readOnly = true)
    public BatchFileHistoryEntity findRequiredByFileName(String fileName) {
        return repository.findByFileName(fileName)
            .orElseThrow(() -> new IllegalArgumentException("batch_file_history が存在しません。fileName=" + fileName));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BatchFileHistoryEntity> findImportedForBusinessDate(LocalDate businessDate) {
        return repository.findAll().stream()
            .filter(item -> businessDate.equals(item.getBusinessDate()))
            .filter(item -> item.getStatus() == FileProcessStatus.IMPORTED || item.getStatus() == FileProcessStatus.ARCHIVED)
            .toList();
    }
}
