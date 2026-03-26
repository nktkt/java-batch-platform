package com.example.batch.service;

import java.time.LocalDate;

public interface BatchOrchestrationService {

    void runDailyPipeline(LocalDate businessDate, String actorId);
}
