package com.example.batch.service;

import com.example.batch.common.exception.RecordValidationException;
import com.example.batch.domain.model.RawCsvRecord;

public interface RecordErrorService {

    void saveSkipError(Long fileHistoryId, Long jobExecutionId, RawCsvRecord record, RecordValidationException exception, String actorId);
}
