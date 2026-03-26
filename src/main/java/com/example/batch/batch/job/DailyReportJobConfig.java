package com.example.batch.batch.job;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.batch.listener.AuditJobExecutionListener;
import com.example.batch.batch.listener.AuditStepExecutionListener;
import com.example.batch.batch.listener.OperationalJobExecutionListener;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.infra.file.DirectoryService;
import com.example.batch.service.LockService;
import com.example.batch.service.ReportService;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersIncrementer;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class DailyReportJobConfig {

    @Bean
    public Job dailyReportJob(
        JobRepository jobRepository,
        Step dailyReportPrecheckStep,
        Step dailyReportOutputStep,
        AuditJobExecutionListener auditJobExecutionListener,
        OperationalJobExecutionListener operationalJobExecutionListener,
        JobParametersIncrementer strictRequestIdIncrementer
    ) {
        return new JobBuilder(BatchConstants.DAILY_REPORT_JOB, jobRepository)
            .incrementer(strictRequestIdIncrementer)
            .listener(auditJobExecutionListener)
            .listener(operationalJobExecutionListener)
            .start(dailyReportPrecheckStep)
            .next(dailyReportOutputStep)
            .build();
    }

    @Bean
    public Step dailyReportPrecheckStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        BatchPlatformProperties properties,
        DirectoryService directoryService,
        LockService lockService,
        AuditStepExecutionListener auditStepExecutionListener
    ) {
        return new StepBuilder("dailyReportPrecheckStep", jobRepository)
            .tasklet(new ReportPrecheckTasklet(properties, directoryService, lockService), transactionManager)
            .listener(auditStepExecutionListener)
            .build();
    }

    @Bean
    public Step dailyReportOutputStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        ReportService reportService,
        AuditStepExecutionListener auditStepExecutionListener
    ) {
        return new StepBuilder("dailyReportOutputStep", jobRepository)
            .tasklet(new ReportOutputTasklet(reportService), transactionManager)
            .listener(auditStepExecutionListener)
            .build();
    }
}
