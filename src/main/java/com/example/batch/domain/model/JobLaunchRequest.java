package com.example.batch.domain.model;

import java.time.LocalDate;

public record JobLaunchRequest(
    String jobName,
    LocalDate businessDate,
    String actorId,
    String targetFile,
    Long fileHistoryId,
    Long restartExecutionId
) {
}
