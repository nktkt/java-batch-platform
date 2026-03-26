package com.example.batch.batch.job;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.service.ReportService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;

@RequiredArgsConstructor
public class ReportOutputTasklet implements Tasklet {

    private final ReportService reportService;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        LocalDate businessDate = LocalDate.parse(chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_BUSINESS_DATE));
        String actorId = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext().getString(BatchConstants.CONTEXT_ACTOR_ID);
        reportService.output(businessDate, chunkContext.getStepContext().getStepExecution().getJobExecutionId(), actorId);
        return RepeatStatus.FINISHED;
    }
}
