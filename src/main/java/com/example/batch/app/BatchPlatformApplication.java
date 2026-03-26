package com.example.batch.app;

import com.example.batch.batch.config.BatchPlatformProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.example.batch")
@EnableScheduling
@EnableConfigurationProperties(BatchPlatformProperties.class)
public class BatchPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(BatchPlatformApplication.class, args);
    }
}
