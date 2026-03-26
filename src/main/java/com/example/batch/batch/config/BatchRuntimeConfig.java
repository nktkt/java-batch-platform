package com.example.batch.batch.config;

import com.example.batch.batch.listener.AuditJobExecutionListener;
import com.example.batch.batch.listener.AuditStepExecutionListener;
import com.example.batch.batch.listener.BatchChunkLoggingListener;
import com.example.batch.batch.listener.CsvRecordSkipListener;
import com.example.batch.batch.listener.OperationalJobExecutionListener;
import com.example.batch.infra.csv.CsvErrorFileWriter;
import com.example.batch.infra.file.FileMoveService;
import com.example.batch.service.AuditService;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.LockService;
import com.example.batch.service.RecordErrorService;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.JobParametersIncrementer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class BatchRuntimeConfig {

    private final BatchPlatformProperties properties;

    @Bean
    public JobParametersIncrementer strictRequestIdIncrementer() {
        return new StrictRequestIdIncrementer();
    }

    @Bean
    public AuditJobExecutionListener auditJobExecutionListener(AuditService auditService) {
        return new AuditJobExecutionListener(auditService);
    }

    @Bean
    public AuditStepExecutionListener auditStepExecutionListener(AuditService auditService) {
        return new AuditStepExecutionListener(auditService);
    }

    @Bean
    public BatchChunkLoggingListener batchChunkLoggingListener() {
        return new BatchChunkLoggingListener();
    }

    @Bean
    @StepScope
    public CsvRecordSkipListener csvRecordSkipListener(RecordErrorService recordErrorService, CsvErrorFileWriter csvErrorFileWriter) {
        return new CsvRecordSkipListener(recordErrorService, csvErrorFileWriter);
    }

    @Bean
    public OperationalJobExecutionListener operationalJobExecutionListener(
        FileHistoryService fileHistoryService,
        LockService lockService,
        FileMoveService fileMoveService
    ) {
        return new OperationalJobExecutionListener(
            fileHistoryService,
            lockService,
            fileMoveService,
            Path.of(properties.getDirectories().getArchive()),
            Path.of(properties.getDirectories().getError())
        );
    }
}
