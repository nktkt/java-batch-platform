package com.example.batch.api.admin;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.util.BusinessDateUtils;
import com.example.batch.domain.model.JobLaunchRequest;
import com.example.batch.service.BatchOrchestrationService;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.JobLaunchService;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class BatchAdminCommandRunner implements ApplicationRunner {

    private final BatchPlatformProperties properties;
    private final JobLaunchService jobLaunchService;
    private final BatchOrchestrationService batchOrchestrationService;
    private final FileHistoryService fileHistoryService;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.getAdmin().isEnabled()) {
            return;
        }

        String command = properties.getAdmin().getCommand();
        if (command == null || "NONE".equalsIgnoreCase(command)) {
            return;
        }

        LocalDate businessDate = BusinessDateUtils.resolve(properties.getAdmin().getBusinessDate(), clock);
        String actorId = properties.getAdmin().getActorId() == null || properties.getAdmin().getActorId().isBlank()
            ? properties.getDefaults().getActorId() : properties.getAdmin().getActorId();

        switch (command.toUpperCase()) {
            case "PIPELINE" -> batchOrchestrationService.runDailyPipeline(businessDate, actorId);
            case "RUN" -> runSingleJob(businessDate, actorId);
            case "RESTART" -> jobLaunchService.restart(properties.getAdmin().getExecutionId());
            default -> log.warn("未対応の管理コマンドです。command={}", command);
        }
    }

    private void runSingleJob(LocalDate businessDate, String actorId) {
        String jobName = properties.getAdmin().getJobName();
        JobLaunchRequest request = new JobLaunchRequest(
            jobName,
            businessDate,
            actorId,
            properties.getAdmin().getTargetFile(),
            resolveFileHistoryId(jobName),
            null
        );
        jobLaunchService.run(request);
    }

    private Long resolveFileHistoryId(String jobName) {
        if (BatchConstants.CUSTOMER_UPSERT_JOB.equals(jobName)) {
            String targetFile = properties.getAdmin().getTargetFile();
            return targetFile == null || targetFile.isBlank() ? null : fileHistoryService.findRequiredByFileName(targetFile).getId();
        }
        return null;
    }
}
