package com.example.batch.batch.config;

import com.example.batch.common.constants.BatchConstants;
import java.time.Instant;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.JobParametersIncrementer;

public class StrictRequestIdIncrementer implements JobParametersIncrementer {

    @Override
    public JobParameters getNext(JobParameters parameters) {
        JobParametersBuilder builder = new JobParametersBuilder(parameters);
        builder.addString(BatchConstants.PARAM_REQUEST_ID, Instant.now().toString());
        return builder.toJobParameters();
    }
}
