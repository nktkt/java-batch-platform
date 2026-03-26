package com.example.batch.service;

import com.example.batch.domain.model.JobLaunchRequest;

public interface JobLaunchService {

    void run(JobLaunchRequest request);

    void restart(long executionId);
}
