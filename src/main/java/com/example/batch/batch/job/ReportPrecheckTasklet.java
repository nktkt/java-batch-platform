package com.example.batch.batch.job;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.exception.ValidationException;
import com.example.batch.infra.file.DirectoryService;
import com.example.batch.service.LockService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;

@RequiredArgsConstructor
public class ReportPrecheckTasklet implements Tasklet {

    private final BatchPlatformProperties properties;
    private final DirectoryService directoryService;
    private final LockService lockService;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        if (properties.getProcessing().isMaintenanceMode()) {
            throw new ValidationException("メンテナンスモード中のためレポート出力を停止しました。");
        }
        directoryService.ensureBaseDirectories();
        LocalDate businessDate = LocalDate.parse(chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_BUSINESS_DATE));
        String actorId = chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_ACTOR_ID);
        Long lockId = lockService.acquire(BatchConstants.DAILY_REPORT_JOB, businessDate, null,
            chunkContext.getStepContext().getStepExecution().getJobExecutionId(), actorId);
        var executionContext = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
        executionContext.putString(BatchConstants.CONTEXT_ACTOR_ID, actorId);
        executionContext.putLong(BatchConstants.CONTEXT_LOCK_ID, lockId);
        return RepeatStatus.FINISHED;
    }
}
