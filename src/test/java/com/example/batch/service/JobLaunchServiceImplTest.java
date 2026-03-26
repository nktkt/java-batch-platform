package com.example.batch.service;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.domain.model.JobLaunchRequest;
import com.example.batch.service.impl.JobLaunchServiceImpl;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobInstance;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.repository.JobRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class JobLaunchServiceImplTest {

    @Test
    void run_shouldPopulateStrictParameters() throws Exception {
        Job job = Mockito.mock(Job.class);
        when(job.getName()).thenReturn(BatchConstants.CSV_IMPORT_JOB);
        JobLauncher jobLauncher = Mockito.mock(JobLauncher.class);
        JobExecution jobExecution = new JobExecution(1L, new JobParameters());
        when(jobLauncher.run(any(Job.class), any(JobParameters.class))).thenReturn(jobExecution);
        JobLaunchServiceImpl service = new JobLaunchServiceImpl(
            Map.of(BatchConstants.CSV_IMPORT_JOB, job),
            jobLauncher,
            Mockito.mock(JobExplorer.class)
        );

        service.run(new JobLaunchRequest(BatchConstants.CSV_IMPORT_JOB, LocalDate.of(2026, 3, 26), "tester", "sample.csv", null, null));

        ArgumentCaptor<JobParameters> captor = ArgumentCaptor.forClass(JobParameters.class);
        Mockito.verify(jobLauncher).run(any(Job.class), captor.capture());
        assertEquals("2026-03-26", captor.getValue().getString(BatchConstants.PARAM_BUSINESS_DATE));
        assertEquals("tester", captor.getValue().getString(BatchConstants.PARAM_ACTOR_ID));
        assertEquals("sample.csv", captor.getValue().getString(BatchConstants.PARAM_TARGET_FILE));
    }
}
