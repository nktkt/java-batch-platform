package com.example.batch.batch.listener;

import com.example.batch.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;

@RequiredArgsConstructor
public class AuditJobExecutionListener implements JobExecutionListener {

    private final AuditService auditService;

    @Override
    public void beforeJob(JobExecution jobExecution) {
        auditService.onJobStart(jobExecution);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        auditService.onJobEnd(jobExecution);
    }
}
