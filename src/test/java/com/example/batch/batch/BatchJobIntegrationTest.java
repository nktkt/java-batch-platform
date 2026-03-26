package com.example.batch.batch;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.domain.enums.FileProcessStatus;
import com.example.batch.repository.BatchFileHistoryRepository;
import com.example.batch.repository.PostgreSqlTestContainerSupport;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class BatchJobIntegrationTest extends PostgreSqlTestContainerSupport {

    @Autowired
    private JobLauncher jobLauncher;

    @Autowired
    private Job csvImportJob;

    @Autowired
    private Job dailyReportJob;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BatchPlatformProperties properties;

    @Autowired
    private BatchFileHistoryRepository batchFileHistoryRepository;

    @BeforeEach
    void setUp() throws Exception {
        truncateAll();
        resetDirectory(Path.of(properties.getDirectories().getInput()));
        resetDirectory(Path.of(properties.getDirectories().getArchive()));
        resetDirectory(Path.of(properties.getDirectories().getError()));
        resetDirectory(Path.of(properties.getDirectories().getWork()));
        resetDirectory(Path.of(properties.getDirectories().getReport()));
    }

    @Test
    void csvImportJob_shouldCompleteAndArchiveFile() throws Exception {
        String fileName = "CUST_UPDATE_20260326010101.csv";
        Files.writeString(Path.of(properties.getDirectories().getInput()).resolve(fileName), """
            record_id,customer_code,name,amount,status,updated_at
            r1,C001,Alice,100.00,ACTIVE,2026-03-26T10:15:30
            r2,C002,Bob,200.50,HOLD,2026-03-26T11:00:00
            """, StandardCharsets.UTF_8);

        JobExecution execution = jobLauncher.run(csvImportJob, new JobParametersBuilder()
            .addString(BatchConstants.PARAM_BUSINESS_DATE, "2026-03-26")
            .addString(BatchConstants.PARAM_ACTOR_ID, "tester")
            .addString(BatchConstants.PARAM_TARGET_FILE, fileName)
            .addString(BatchConstants.PARAM_REQUEST_ID, UUID.randomUUID().toString())
            .toJobParameters());

        assertEquals("COMPLETED", execution.getExitStatus().getExitCode());
        assertEquals(2L, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM customer_data_staging", Long.class));
        assertTrue(Files.exists(Path.of(properties.getDirectories().getArchive()).resolve(fileName)));
        assertEquals(FileProcessStatus.ARCHIVED, batchFileHistoryRepository.findByFileName(fileName).orElseThrow().getStatus());
    }

    @Test
    void csvImportJob_shouldFailAndMoveFileWhenSkipLimitExceeded() throws Exception {
        String fileName = "CUST_UPDATE_20260326020202.csv";
        StringBuilder builder = new StringBuilder("record_id,customer_code,name,amount,status,updated_at\n");
        for (int index = 0; index < 60; index++) {
            builder.append("r").append(index).append(",C").append(index).append(",Alice,INVALID,ACTIVE,2026-03-26T10:15:30\n");
        }
        Files.writeString(Path.of(properties.getDirectories().getInput()).resolve(fileName), builder.toString(), StandardCharsets.UTF_8);

        JobExecution execution = jobLauncher.run(csvImportJob, new JobParametersBuilder()
            .addString(BatchConstants.PARAM_BUSINESS_DATE, "2026-03-26")
            .addString(BatchConstants.PARAM_ACTOR_ID, "tester")
            .addString(BatchConstants.PARAM_TARGET_FILE, fileName)
            .addString(BatchConstants.PARAM_REQUEST_ID, UUID.randomUUID().toString())
            .toJobParameters());

        assertEquals("FAILED", execution.getStatus().name());
        assertTrue(Files.exists(Path.of(properties.getDirectories().getError()).resolve(fileName)));
    }

    @Test
    void dailyReportJob_shouldGenerateCsvAndExcel() throws Exception {
        jdbcTemplate.update("""
            INSERT INTO report_history
                (business_date, spring_job_execution_id, csv_file_name, excel_file_name, csv_file_path, excel_file_path, report_status, summary_json, output_at, created_at, created_by, updated_at, updated_by, version)
            VALUES ('2026-03-25', 1, 'old.csv', 'old.xlsx', '/tmp/old.csv', '/tmp/old.xlsx', 'COMPLETED', '{}', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', CURRENT_TIMESTAMP, 'system', 0)
            """);
        jdbcTemplate.update("""
            INSERT INTO batch_file_history
                (business_date, file_name, file_hash, file_size, total_record_count, valid_record_count, error_record_count, skip_record_count,
                 header_valid, received_at, status, source_path, actor_id, created_at, created_by, updated_at, updated_by, version)
            VALUES ('2026-03-26', 'CUST_UPDATE_20260326030303.csv', 'hash-report', 10, 1, 1, 0, 0, true, CURRENT_TIMESTAMP,
                    'ARCHIVED', '/tmp/input.csv', 'system', CURRENT_TIMESTAMP, 'system', CURRENT_TIMESTAMP, 'system', 0)
            """);
        jdbcTemplate.update("""
            INSERT INTO customer_data
                (customer_code, name, amount, status, source_record_id, source_updated_at, last_file_history_id, deleted, created_at, created_by, updated_at, updated_by, version)
            VALUES ('C001', 'Alice', 100.00, 'ACTIVE', 'r1', CURRENT_TIMESTAMP, 1, false, CURRENT_TIMESTAMP, 'system', CURRENT_TIMESTAMP, 'system', 0)
            """);

        JobExecution execution = jobLauncher.run(dailyReportJob, new JobParametersBuilder()
            .addString(BatchConstants.PARAM_BUSINESS_DATE, "2026-03-26")
            .addString(BatchConstants.PARAM_ACTOR_ID, "system")
            .addString(BatchConstants.PARAM_REQUEST_ID, UUID.randomUUID().toString())
            .toJobParameters());

        assertEquals("COMPLETED", execution.getExitStatus().getExitCode());
        assertTrue(Files.list(Path.of(properties.getDirectories().getReport())).anyMatch(path -> path.toString().endsWith(".csv")));
        assertTrue(Files.list(Path.of(properties.getDirectories().getReport())).anyMatch(path -> path.toString().endsWith(".xlsx")));
    }

    private void truncateAll() {
        jdbcTemplate.execute("""
            TRUNCATE TABLE batch_step_execution_context, batch_step_execution, batch_job_execution_context,
                           batch_job_execution_params, batch_job_execution, batch_job_instance,
                           report_history, record_error_history, customer_data, customer_data_staging,
                           batch_step_history, batch_job_history, batch_file_history, job_execution_lock RESTART IDENTITY CASCADE
            """);
    }

    private void resetDirectory(Path directory) throws IOException {
        if (Files.exists(directory)) {
            try (var walk = Files.walk(directory)) {
                walk.sorted(Comparator.reverseOrder())
                    .filter(path -> !path.equals(directory))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ex) {
                            throw new IllegalStateException(ex);
                        }
                    });
            }
        }
        Files.createDirectories(directory);
    }
}
