package com.example.batch.infra.audit;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.logging.MdcUtils;
import com.example.batch.domain.entity.BatchJobHistoryEntity;
import com.example.batch.domain.entity.BatchStepHistoryEntity;
import com.example.batch.domain.enums.JobExecutionResult;
import com.example.batch.repository.BatchJobHistoryRepository;
import com.example.batch.repository.BatchStepHistoryRepository;
import com.example.batch.service.AuditService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.lang.Math;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameter;
import org.springframework.batch.core.StepExecution;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditTrailServiceImpl implements AuditService {

    private final BatchJobHistoryRepository batchJobHistoryRepository;
    private final BatchStepHistoryRepository batchStepHistoryRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    @Transactional
    public void onJobStart(JobExecution jobExecution) {
        BatchJobHistoryEntity entity = new BatchJobHistoryEntity();
        LocalDate businessDate = LocalDate.parse(jobExecution.getJobParameters().getString(BatchConstants.PARAM_BUSINESS_DATE));
        String actorId = jobExecution.getJobParameters().getString(BatchConstants.PARAM_ACTOR_ID, "system");
        entity.setSpringJobExecutionId(jobExecution.getId());
        entity.setSpringJobInstanceId(jobExecution.getJobInstance().getInstanceId());
        entity.setJobName(jobExecution.getJobInstance().getJobName());
        entity.setBusinessDate(businessDate);
        entity.setTargetFileName(jobExecution.getJobParameters().getString(BatchConstants.PARAM_TARGET_FILE));
        entity.setActorId(actorId);
        entity.setParametersJson(toJson(jobExecution.getJobParameters().getParameters()));
        entity.setExecutionStatus(JobExecutionResult.RUNNING);
        entity.setStartedAt(LocalDateTime.now(clock));
        entity.setCreatedBy(actorId);
        entity.setUpdatedBy(actorId);
        BatchJobHistoryEntity saved = batchJobHistoryRepository.save(entity);
        jobExecution.getExecutionContext().putLong(BatchConstants.CONTEXT_JOB_HISTORY_ID, saved.getId());
        MdcUtils.put("executionId", jobExecution.getId());
        MdcUtils.put("jobName", jobExecution.getJobInstance().getJobName());
        MdcUtils.put("businessDate", businessDate);
        log.info("ジョブ開始 jobName={}, executionId={}, businessDate={}, targetFile={}",
            entity.getJobName(), jobExecution.getId(), businessDate, entity.getTargetFileName());
    }

    @Override
    @Transactional
    public void onJobEnd(JobExecution jobExecution) {
        Long jobHistoryId = jobExecution.getExecutionContext().getLong(BatchConstants.CONTEXT_JOB_HISTORY_ID, 0L);
        if (jobHistoryId == 0L) {
            return;
        }
        BatchJobHistoryEntity entity = batchJobHistoryRepository.findById(jobHistoryId).orElseThrow();
        entity.setExecutionStatus(toResult(jobExecution.getStatus()));
        entity.setResultCode(jobExecution.getExitStatus().getExitCode());
        entity.setMessage(truncate(jobExecution.getExitStatus().getExitDescription()));
        entity.setEndedAt(LocalDateTime.now(clock));
        entity.setDurationMillis(entity.getStartedAt() == null ? null :
            java.time.Duration.between(entity.getStartedAt(), entity.getEndedAt()).toMillis());
        entity.setInputRecordCount((int) jobExecution.getExecutionContext().getLong(BatchConstants.CONTEXT_FILE_TOTAL_COUNT, 0L));
        entity.setSkipCount(totalSkipCount(jobExecution));
        entity.setSuccessCount(totalWriteCount(jobExecution));
        entity.setErrorCount(totalProcessSkipCount(jobExecution));
        entity.setInsertCount(jobExecution.getExecutionContext().getInt(BatchConstants.CONTEXT_INSERT_COUNT, 0));
        entity.setUpdateCount(jobExecution.getExecutionContext().getInt(BatchConstants.CONTEXT_UPDATE_COUNT, 0));
        entity.setNoChangeCount(jobExecution.getExecutionContext().getInt(BatchConstants.CONTEXT_NO_CHANGE_COUNT, 0));
        entity.setFileHash(jobExecution.getExecutionContext().getString(BatchConstants.CONTEXT_FILE_HASH, null));
        batchJobHistoryRepository.save(entity);
        log.info("ジョブ終了 jobName={}, executionId={}, status={}, durationMillis={}",
            entity.getJobName(), jobExecution.getId(), entity.getExecutionStatus(), entity.getDurationMillis());
        MdcUtils.clearBatchContext();
    }

    @Override
    @Transactional
    public void onStepStart(StepExecution stepExecution) {
        Long jobHistoryId = stepExecution.getJobExecution().getExecutionContext().getLong(BatchConstants.CONTEXT_JOB_HISTORY_ID, 0L);
        if (jobHistoryId == 0L) {
            return;
        }
        BatchJobHistoryEntity batchJobHistory = batchJobHistoryRepository.findById(jobHistoryId).orElseThrow();
        BatchStepHistoryEntity entity = new BatchStepHistoryEntity();
        entity.setBatchJobHistory(batchJobHistory);
        entity.setSpringStepExecutionId(stepExecution.getId());
        entity.setStepName(stepExecution.getStepName());
        entity.setExecutionStatus(JobExecutionResult.RUNNING);
        entity.setStartedAt(LocalDateTime.now(clock));
        entity.setCreatedBy(batchJobHistory.getActorId());
        entity.setUpdatedBy(batchJobHistory.getActorId());
        BatchStepHistoryEntity saved = batchStepHistoryRepository.save(entity);
        stepExecution.getExecutionContext().putLong("stepHistoryId", saved.getId());
    }

    @Override
    @Transactional
    public void onStepEnd(StepExecution stepExecution) {
        Long stepHistoryId = stepExecution.getExecutionContext().getLong("stepHistoryId", 0L);
        if (stepHistoryId == 0L) {
            return;
        }
        BatchStepHistoryEntity entity = batchStepHistoryRepository.findById(stepHistoryId).orElseThrow();
        entity.setReadCount(Math.toIntExact(stepExecution.getReadCount()));
        entity.setWriteCount(Math.toIntExact(stepExecution.getWriteCount()));
        entity.setSkipCount(Math.toIntExact(stepExecution.getSkipCount()));
        entity.setCommitCount(Math.toIntExact(stepExecution.getCommitCount()));
        entity.setRollbackCount(Math.toIntExact(stepExecution.getRollbackCount()));
        entity.setFilterCount(Math.toIntExact(stepExecution.getFilterCount()));
        entity.setExecutionStatus(toResult(stepExecution.getStatus()));
        entity.setExitCode(stepExecution.getExitStatus().getExitCode());
        entity.setMessage(truncate(stepExecution.getExitStatus().getExitDescription()));
        entity.setEndedAt(LocalDateTime.now(clock));
        entity.setDurationMillis(entity.getStartedAt() == null ? null :
            java.time.Duration.between(entity.getStartedAt(), entity.getEndedAt()).toMillis());
        batchStepHistoryRepository.save(entity);
    }

    private String toJson(Map<String, JobParameter<?>> parameters) {
        try {
            Map<String, Object> map = new LinkedHashMap<>();
            parameters.forEach((key, value) -> map.put(key, value.getValue()));
            return objectMapper.writeValueAsString(map);
        } catch (JsonProcessingException ex) {
            return "{\"error\":\"serialization_failed\"}";
        }
    }

    private JobExecutionResult toResult(BatchStatus status) {
        return switch (status) {
            case COMPLETED -> JobExecutionResult.COMPLETED;
            case FAILED, ABANDONED, STOPPED -> JobExecutionResult.FAILED;
            case STARTING, STARTED, STOPPING -> JobExecutionResult.RUNNING;
            default -> JobExecutionResult.SKIPPED;
        };
    }

    private int totalSkipCount(JobExecution jobExecution) {
        return Math.toIntExact(jobExecution.getStepExecutions().stream().mapToLong(StepExecution::getSkipCount).sum());
    }

    private int totalWriteCount(JobExecution jobExecution) {
        return Math.toIntExact(jobExecution.getStepExecutions().stream().mapToLong(StepExecution::getWriteCount).sum());
    }

    private int totalProcessSkipCount(JobExecution jobExecution) {
        return Math.toIntExact(jobExecution.getStepExecutions().stream().mapToLong(StepExecution::getProcessSkipCount).sum());
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > 500 ? value.substring(0, 500) : value;
    }
}
