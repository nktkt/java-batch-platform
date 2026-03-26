package com.example.batch.scheduler;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.util.BusinessDateUtils;
import com.example.batch.service.BatchOrchestrationService;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "application.batch.scheduler", name = "enabled", havingValue = "true")
public class DailyBatchScheduler {

    private final BatchPlatformProperties properties;
    private final BatchOrchestrationService batchOrchestrationService;
    private final Clock clock;

    @Scheduled(cron = "${application.batch.scheduler.cron}")
    public void runDaily() {
        var businessDate = BusinessDateUtils.resolve(properties.getDefaults().getBusinessDate(), clock);
        batchOrchestrationService.runDailyPipeline(businessDate, properties.getDefaults().getSystemUser());
        log.info("スケジューラから日次バッチを起動しました。businessDate={}", businessDate);
    }
}
