package com.example.batch.batch.listener;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.exception.RecordValidationException;
import com.example.batch.domain.model.RawCsvRecord;
import com.example.batch.domain.model.StagingCustomerRecord;
import com.example.batch.infra.csv.CsvErrorFileWriter;
import com.example.batch.service.RecordErrorService;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.SkipListener;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;

@Slf4j
@RequiredArgsConstructor
public class CsvRecordSkipListener implements SkipListener<RawCsvRecord, StagingCustomerRecord>, StepExecutionListener {

    private final RecordErrorService recordErrorService;
    private final CsvErrorFileWriter errorFileWriter;
    private StepExecution stepExecution;

    @Override
    public void beforeStep(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
    }

    @Override
    public void onSkipInProcess(RawCsvRecord item, Throwable t) {
        if (t instanceof RecordValidationException exception) {
            Long fileHistoryId = stepExecution.getJobExecution().getExecutionContext().getLong(BatchConstants.CONTEXT_FILE_HISTORY_ID);
            Long jobExecutionId = stepExecution.getJobExecution().getId();
            String actorId = stepExecution.getJobExecution().getExecutionContext().getString(BatchConstants.CONTEXT_ACTOR_ID);
            Path errorFilePath = Path.of(stepExecution.getJobExecution().getExecutionContext().getString(BatchConstants.CONTEXT_FILE_ERROR_PATH));
            recordErrorService.saveSkipError(fileHistoryId, jobExecutionId, item, exception, actorId);
            errorFileWriter.append(errorFilePath, exception.getLineNumber(), exception.getClass().getSimpleName(),
                exception.getFieldName(), exception.getRawRecord(), exception.getMessage());
            log.warn("レコードスキップ lineNumber={}, field={}, reason={}", exception.getLineNumber(), exception.getFieldName(), exception.getMessage());
        }
    }
}
