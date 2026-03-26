package com.example.batch.service.impl;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.domain.model.JobLaunchRequest;
import com.example.batch.service.JobLaunchService;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.explore.JobExplorer;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JobLaunchServiceImpl implements JobLaunchService {

    private final Map<String, Job> jobs;
    private final JobLauncher jobLauncher;
    private final JobExplorer jobExplorer;

    @Override
    public void run(JobLaunchRequest request) {
        try {
            Job job = jobs.get(request.jobName());
            if (job == null) {
                throw new IllegalArgumentException("ジョブ定義が存在しません。jobName=" + request.jobName());
            }
            JobParametersBuilder builder = new JobParametersBuilder()
                .addString(BatchConstants.PARAM_BUSINESS_DATE, request.businessDate().toString())
                .addString(BatchConstants.PARAM_ACTOR_ID, request.actorId())
                .addString(BatchConstants.PARAM_REQUEST_ID, Instant.now().toString());
            if (request.targetFile() != null && !request.targetFile().isBlank()) {
                builder.addString(BatchConstants.PARAM_TARGET_FILE, request.targetFile());
            }
            if (request.fileHistoryId() != null) {
                builder.addLong(BatchConstants.PARAM_FILE_HISTORY_ID, request.fileHistoryId());
            }
            JobExecution execution = jobLauncher.run(job, builder.toJobParameters());
            if (!execution.getStatus().isUnsuccessful() && execution.getStatus().isRunning()) {
                return;
            }
            if (execution.getStatus().isUnsuccessful()) {
                throw new IllegalStateException("ジョブが異常終了しました。jobName=" + request.jobName() + ", executionId=" + execution.getId());
            }
        } catch (Exception ex) {
            throw new IllegalStateException("ジョブ起動に失敗しました。jobName=" + request.jobName(), ex);
        }
    }

    @Override
    public void restart(long executionId) {
        try {
            var previousExecution = jobExplorer.getJobExecution(executionId);
            if (previousExecution == null) {
                throw new IllegalArgumentException("再起動対象の JobExecution が存在しません。executionId=" + executionId);
            }
            Job job = jobs.get(previousExecution.getJobInstance().getJobName());
            if (job == null) {
                throw new IllegalArgumentException("ジョブ定義が存在しません。jobName=" + previousExecution.getJobInstance().getJobName());
            }
            jobLauncher.run(job, previousExecution.getJobParameters());
        } catch (Exception ex) {
            throw new IllegalStateException("ジョブ再起動に失敗しました。executionId=" + executionId, ex);
        }
    }
}
