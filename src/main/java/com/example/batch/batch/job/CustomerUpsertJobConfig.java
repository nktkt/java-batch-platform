package com.example.batch.batch.job;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.batch.listener.AuditJobExecutionListener;
import com.example.batch.batch.listener.AuditStepExecutionListener;
import com.example.batch.batch.listener.BatchChunkLoggingListener;
import com.example.batch.batch.listener.OperationalJobExecutionListener;
import com.example.batch.batch.writer.CustomerUpsertWriter;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.exception.RetryableSystemException;
import com.example.batch.domain.model.StagingCustomerRecord;
import com.example.batch.infra.db.CustomerDataJdbcRepository;
import com.example.batch.infra.db.StagingJdbcRepository;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.LockService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersIncrementer;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.PlatformTransactionManager;
import javax.sql.DataSource;

@Configuration
public class CustomerUpsertJobConfig {

    @Bean
    public Job customerUpsertJob(
        JobRepository jobRepository,
        Step customerUpsertPrecheckStep,
        Step customerUpsertStep,
        AuditJobExecutionListener auditJobExecutionListener,
        OperationalJobExecutionListener operationalJobExecutionListener,
        JobParametersIncrementer strictRequestIdIncrementer
    ) {
        return new JobBuilder(BatchConstants.CUSTOMER_UPSERT_JOB, jobRepository)
            .incrementer(strictRequestIdIncrementer)
            .listener(auditJobExecutionListener)
            .listener(operationalJobExecutionListener)
            .start(customerUpsertPrecheckStep)
            .next(customerUpsertStep)
            .build();
    }

    @Bean
    public Step customerUpsertPrecheckStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        FileHistoryService fileHistoryService,
        LockService lockService,
        AuditStepExecutionListener auditStepExecutionListener
    ) {
        return new StepBuilder("customerUpsertPrecheckStep", jobRepository)
            .tasklet(new UpsertPrecheckTasklet(fileHistoryService, lockService), transactionManager)
            .listener(auditStepExecutionListener)
            .build();
    }

    @Bean
    public Step customerUpsertStep(
        JobRepository jobRepository,
        PlatformTransactionManager transactionManager,
        BatchPlatformProperties properties,
        ItemReader<StagingCustomerRecord> stagingRecordReader,
        ItemWriter<StagingCustomerRecord> customerUpsertWriter,
        AuditStepExecutionListener auditStepExecutionListener,
        BatchChunkLoggingListener batchChunkLoggingListener
    ) {
        return new StepBuilder("customerUpsertStep", jobRepository)
            .<StagingCustomerRecord, StagingCustomerRecord>chunk(properties.getProcessing().getChunkSize(), transactionManager)
            .reader(stagingRecordReader)
            .writer(customerUpsertWriter)
            .faultTolerant()
            .retry(RetryableSystemException.class)
            .retryLimit(properties.getProcessing().getRetryLimit())
            .listener(auditStepExecutionListener)
            .listener(batchChunkLoggingListener)
            .listener((org.springframework.batch.core.StepExecutionListener) customerUpsertWriter)
            .build();
    }

    @Bean
    @StepScope
    public ItemReader<StagingCustomerRecord> stagingRecordReader(
        DataSource dataSource,
        @Value("#{jobParameters['fileHistoryId']}") Long fileHistoryId
    ) {
        JdbcCursorItemReader<StagingCustomerRecord> reader = new JdbcCursorItemReader<>();
        reader.setDataSource(dataSource);
        reader.setName("stagingRecordReader");
        reader.setSql("""
            SELECT line_number, record_id, customer_code, name, amount, status, source_updated_at, raw_record
              FROM customer_data_staging
             WHERE file_history_id = ?
               AND validation_status = 'VALID'
               AND processing_status = 'PENDING'
             ORDER BY id
            """);
        reader.setPreparedStatementSetter(ps -> ps.setLong(1, fileHistoryId));
        reader.setRowMapper(new StagingRecordRowMapper());
        return reader;
    }

    @Bean
    @StepScope
    public ItemWriter<StagingCustomerRecord> customerUpsertWriter(
        CustomerDataJdbcRepository customerDataJdbcRepository,
        StagingJdbcRepository stagingJdbcRepository,
        @Value("#{jobExecutionContext['fileHistoryId']}") Long fileHistoryId,
        @Value("#{jobExecutionContext['actorId']}") String actorId
    ) {
        return new CustomerUpsertWriter(customerDataJdbcRepository, stagingJdbcRepository, fileHistoryId, actorId);
    }

    private static class StagingRecordRowMapper implements RowMapper<StagingCustomerRecord> {
        @Override
        public StagingCustomerRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
            return new StagingCustomerRecord(
                rs.getInt("line_number"),
                rs.getString("record_id"),
                rs.getString("customer_code"),
                rs.getString("name"),
                rs.getBigDecimal("amount"),
                rs.getString("status"),
                rs.getTimestamp("source_updated_at").toLocalDateTime(),
                rs.getString("raw_record")
            );
        }
    }
}
