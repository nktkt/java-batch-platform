package com.example.batch.batch.job;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.LockService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;

@RequiredArgsConstructor
public class UpsertPrecheckTasklet implements Tasklet {

    private final FileHistoryService fileHistoryService;
    private final LockService lockService;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        Long fileHistoryId = chunkContext.getStepContext().getStepExecution().getJobParameters().getLong(BatchConstants.PARAM_FILE_HISTORY_ID);
        if (fileHistoryId == null) {
            throw new IllegalArgumentException("customerUpsertJob には fileHistoryId が必要です。");
        }
        BatchFileHistoryEntity fileHistory = fileHistoryService.findRequired(fileHistoryId);
        LocalDate businessDate = LocalDate.parse(chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_BUSINESS_DATE));
        String actorId = chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_ACTOR_ID);
        Long lockId = lockService.acquire(BatchConstants.CUSTOMER_UPSERT_JOB, businessDate, fileHistory.getFileName(),
            chunkContext.getStepContext().getStepExecution().getJobExecutionId(), actorId);
        var executionContext = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
        executionContext.putLong(BatchConstants.CONTEXT_FILE_HISTORY_ID, fileHistoryId);
        executionContext.putString(BatchConstants.CONTEXT_FILE_NAME, fileHistory.getFileName());
        executionContext.putString(BatchConstants.CONTEXT_ACTOR_ID, actorId);
        executionContext.putLong(BatchConstants.CONTEXT_LOCK_ID, lockId);
        return RepeatStatus.FINISHED;
    }
}
