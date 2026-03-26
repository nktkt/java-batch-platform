package com.example.batch.service.impl;

import com.example.batch.common.exception.RecordValidationException;
import com.example.batch.domain.entity.RecordErrorHistoryEntity;
import com.example.batch.domain.model.RawCsvRecord;
import com.example.batch.repository.RecordErrorHistoryRepository;
import com.example.batch.service.RecordErrorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecordErrorServiceImpl implements RecordErrorService {

    private final RecordErrorHistoryRepository repository;

    @Override
    @Transactional
    public void saveSkipError(Long fileHistoryId, Long jobExecutionId, RawCsvRecord record, RecordValidationException exception, String actorId) {
        RecordErrorHistoryEntity entity = new RecordErrorHistoryEntity();
        entity.setFileHistoryId(fileHistoryId);
        entity.setSpringJobExecutionId(jobExecutionId);
        entity.setLineNumber(exception.getLineNumber());
        entity.setFieldName(exception.getFieldName());
        entity.setErrorType(exception.getClass().getSimpleName());
        entity.setErrorMessage(exception.getMessage());
        entity.setRawRecord(exception.getRawRecord() != null ? exception.getRawRecord() : record.rawText());
        entity.setSkipped(true);
        entity.setCreatedBy(actorId);
        entity.setUpdatedBy(actorId);
        repository.save(entity);
    }
}
