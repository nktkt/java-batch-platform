package com.example.batch.batch.listener;

import com.example.batch.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;

@RequiredArgsConstructor
public class AuditStepExecutionListener implements StepExecutionListener {

    private final AuditService auditService;

    @Override
    public void beforeStep(StepExecution stepExecution) {
        auditService.onStepStart(stepExecution);
    }

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        auditService.onStepEnd(stepExecution);
        return stepExecution.getExitStatus();
    }
}
