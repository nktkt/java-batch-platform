package com.example.batch.service;

import java.time.LocalDate;

public interface LockService {

    Long acquire(String jobName, LocalDate businessDate, String targetFileName, Long springJobExecutionId, String actorId);

    void release(Long lockId, String message);
}
