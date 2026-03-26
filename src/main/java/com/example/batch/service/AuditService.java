package com.example.batch.service;

import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.StepExecution;

public interface AuditService {

    void onJobStart(JobExecution jobExecution);

    void onJobEnd(JobExecution jobExecution);

    void onStepStart(StepExecution stepExecution);

    void onStepEnd(StepExecution stepExecution);
}
