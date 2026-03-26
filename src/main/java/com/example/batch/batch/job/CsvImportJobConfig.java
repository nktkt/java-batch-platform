package com.example.batch.batch.job;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.batch.listener.AuditJobExecutionListener;
import com.example.batch.batch.listener.AuditStepExecutionListener;
import com.example.batch.batch.listener.BatchChunkLoggingListener;
import com.example.batch.batch.listener.CsvRecordSkipListener;
import com.example.batch.batch.listener.OperationalJobExecutionListener;
import com.example.batch.batch.processor.CsvImportProcessor;
import com.example.batch.batch.writer.StagingCustomerRecordWriter;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.exception.RecordValidationException;
import com.example.batch.domain.model.RawCsvRecord;
import com.example.batch.domain.model.StagingCustomerRecord;
import com.example.batch.infra.csv.CsvErrorFileWriter;
import com.example.batch.infra.csv.CsvFileInspector;
import com.example.batch.infra.csv.OpenCsvCustomerRecordReader;
import com.example.batch.infra.db.StagingJdbcRepository;
import com.example.batch.infra.file.DirectoryService;
import com.example.batch.service.CsvRecordValidationService;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.LockService;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersIncrementer;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class CsvImportJobConfig {

    @Bean
    public Job csvImportJob(
        JobRepository jobRepository,
        Step csvImportPrecheckStep,
        Step csvImportStep,
        AuditJobExecutionListener auditJobExecutionListener,
        OperationalJobExecutionListener operationalJobExecutionListener,
        JobParametersIncrementer strictRequestIdIncrementer
    ) {
        return new JobBuilder(BatchConstants.CSV_IMPORT_JOB, jobRepository)
            .incrementer(strictRequestIdIncrementer)
            .listener(auditJobExecutionListener)
            .listener(operationalJobExecutionListener)
            .start(csvImportPrecheckStep)
            .next(csvImportStep)
            .build();
    }

    @Bean
    public Step csvImportPrecheckStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        BatchPlatformProperties properties,
        DirectoryService directoryService,
        CsvFileInspector csvFileInspector,
        FileHistoryService fileHistoryService,
        LockService lockService,
        CsvErrorFileWriter csvErrorFileWriter,
        AuditStepExecutionListener auditStepExecutionListener
    ) {
        return new StepBuilder("csvImportPrecheckStep", jobRepository)
            .tasklet(new CsvImportPrecheckTasklet(properties, directoryService, csvFileInspector, fileHistoryService, lockService, csvErrorFileWriter),
                transactionManager)
            .listener(auditStepExecutionListener)
            .build();
    }

    @Bean
    public Step csvImportStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        BatchPlatformProperties properties,
        ItemReader<RawCsvRecord> csvImportReader,
        ItemProcessor<RawCsvRecord, StagingCustomerRecord> csvImportProcessor,
        ItemWriter<StagingCustomerRecord> stagingCustomerRecordWriter,
        AuditStepExecutionListener auditStepExecutionListener,
        BatchChunkLoggingListener batchChunkLoggingListener,
        CsvRecordSkipListener csvRecordSkipListener
    ) {
        return new StepBuilder("csvImportStep", jobRepository)
            .<RawCsvRecord, StagingCustomerRecord>chunk(properties.getProcessing().getChunkSize(), transactionManager)
            .reader(csvImportReader)
            .processor(csvImportProcessor)
            .writer(stagingCustomerRecordWriter)
            .faultTolerant()
            .skip(RecordValidationException.class)
            .skipLimit(properties.getProcessing().getSkipLimit())
            .listener(auditStepExecutionListener)
            .listener(batchChunkLoggingListener)
            .listener(csvRecordSkipListener)
            .build();
    }

    @Bean
    @StepScope
    public ItemReader<RawCsvRecord> csvImportReader(
        BatchPlatformProperties properties,
        @Value("#{jobExecutionContext['filePath']}") String filePath
    ) {
        OpenCsvCustomerRecordReader reader = new OpenCsvCustomerRecordReader(properties);
        reader.setPath(java.nio.file.Path.of(filePath));
        return reader;
    }

    @Bean
    @StepScope
    public ItemProcessor<RawCsvRecord, StagingCustomerRecord> csvImportProcessor(CsvRecordValidationService validationService) {
        return new CsvImportProcessor(validationService);
    }

    @Bean
    @StepScope
    public ItemWriter<StagingCustomerRecord> stagingCustomerRecordWriter(
        StagingJdbcRepository stagingJdbcRepository,
        @Value("#{jobExecutionContext['fileHistoryId']}") Long fileHistoryId,
        @Value("#{jobExecution.id}") Long jobExecutionId,
        @Value("#{jobExecutionContext['actorId']}") String actorId
    ) {
        return new StagingCustomerRecordWriter(stagingJdbcRepository, fileHistoryId, jobExecutionId, actorId);
    }
}
