package com.example.batch.batch.listener;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.logging.LogMaskingUtils;
import com.example.batch.domain.enums.FileProcessStatus;
import com.example.batch.infra.file.FileMoveService;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.LockService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.Math;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.StepExecution;

@Slf4j
@RequiredArgsConstructor
public class OperationalJobExecutionListener implements JobExecutionListener {

    private final FileHistoryService fileHistoryService;
    private final LockService lockService;
    private final FileMoveService fileMoveService;
    private final Path archiveDirectory;
    private final Path errorDirectory;

    @Override
    public void afterJob(JobExecution jobExecution) {
        Long lockId = jobExecution.getExecutionContext().getLong(BatchConstants.CONTEXT_LOCK_ID, 0L);
        Long fileHistoryId = jobExecution.getExecutionContext().getLong(BatchConstants.CONTEXT_FILE_HISTORY_ID, 0L);
        try {
            if (BatchConstants.CSV_IMPORT_JOB.equals(jobExecution.getJobInstance().getJobName()) && fileHistoryId != 0L) {
                Path source = Path.of(jobExecution.getExecutionContext().getString(BatchConstants.CONTEXT_FILE_PATH));
                Path errorFilePath = Path.of(jobExecution.getExecutionContext().getString(BatchConstants.CONTEXT_FILE_ERROR_PATH));
                StepExecution importStep = jobExecution.getStepExecutions().stream()
                    .filter(step -> step.getStepName().equals("csvImportStep"))
                    .findFirst()
                    .orElse(null);
                int validCount = importStep == null ? 0 : Math.toIntExact(importStep.getWriteCount());
                int skipCount = importStep == null ? 0 : Math.toIntExact(importStep.getSkipCount());
                int errorCount = importStep == null ? 0 : Math.toIntExact(importStep.getProcessSkipCount());

                if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
                    fileHistoryService.markImported(fileHistoryId, validCount, errorCount, skipCount, errorFilePath);
                    Path moved = fileMoveService.move(source, archiveDirectory);
                    fileHistoryService.markArchived(fileHistoryId, moved);
                    if (!Files.exists(errorFilePath) || skipCount == 0) {
                        log.info("取込完了 file={}, hash={}, total={}, success={}, skip={}",
                            LogMaskingUtils.mask(source.getFileName().toString()),
                            jobExecution.getExecutionContext().getString(BatchConstants.CONTEXT_FILE_HASH, ""),
                            jobExecution.getExecutionContext().getLong(BatchConstants.CONTEXT_FILE_TOTAL_COUNT, 0L),
                            validCount, skipCount);
                    }
                } else {
                    Path moved = Files.exists(source) ? fileMoveService.move(source, errorDirectory) : errorDirectory.resolve(source.getFileName());
                    fileHistoryService.markErrored(fileHistoryId, jobExecution.getExitStatus().getExitDescription(), moved);
                }
            }
        } catch (Exception ex) {
            log.error("ジョブ後処理に失敗しました。executionId={}", jobExecution.getId(), ex);
        } finally {
            if (lockId != 0L) {
                lockService.release(lockId, jobExecution.getStatus().name());
            }
        }
    }
}
