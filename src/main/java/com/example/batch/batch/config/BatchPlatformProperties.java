package com.example.batch.batch.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "application.batch")
public class BatchPlatformProperties {

    private final Scheduler scheduler = new Scheduler();
    private final Admin admin = new Admin();
    private final Directories directories = new Directories();
    private final Csv csv = new Csv();
    private final Processing processing = new Processing();
    private final Report report = new Report();
    private final Security security = new Security();
    private final Defaults defaults = new Defaults();
    private final Mail mail = new Mail();

    @Getter
    @Setter
    public static class Scheduler {
        private boolean enabled;
        @NotBlank
        private String cron;
    }

    @Getter
    @Setter
    public static class Admin {
        private boolean enabled;
        @NotBlank
        private String command = "NONE";
        private String jobName;
        private String actorId;
        private String businessDate;
        private String targetFile;
        private long executionId;
    }

    @Getter
    @Setter
    public static class Directories {
        @NotBlank
        private String input;
        @NotBlank
        private String work;
        @NotBlank
        private String archive;
        @NotBlank
        private String error;
        @NotBlank
        private String report;
        @NotBlank
        private String temp;
        @NotBlank
        private String log;
    }

    @Getter
    @Setter
    public static class Csv {
        @NotBlank
        private String filePattern;
        @NotEmpty
        private List<String> expectedHeader = new ArrayList<>();
        @NotBlank
        private String charset = "UTF-8";
        @Min(1)
        private long maxRecordCount = 500_000;
    }

    @Getter
    @Setter
    public static class Processing {
        @Min(1)
        private int chunkSize = 500;
        @Min(0)
        private int skipLimit = 50;
        @Min(0)
        private int retryLimit = 3;
        @Min(1)
        private int commitInterval = 500;
        @Min(1)
        private long lockTimeoutSeconds = 900;
        private double skipThresholdRate = 0.05d;
        private boolean maintenanceMode;
    }

    @Getter
    @Setter
    public static class Report {
        @NotBlank
        private String csvPrefix = "DAILY_BATCH_REPORT";
        @NotBlank
        private String excelPrefix = "DAILY_BATCH_REPORT";
    }

    @Getter
    @Setter
    public static class Security {
        private boolean maskingEnabled = true;
        private boolean pathTraversalCheckEnabled = true;
    }

    @Getter
    @Setter
    public static class Defaults {
        private String businessDate;
        @NotBlank
        private String actorId = "system";
        @NotBlank
        private String systemUser = "system";
    }

    @Getter
    @Setter
    public static class Mail {
        private boolean enabled;
        private String host;
        private int port = 25;
        private String username;
        private String password;
        private String from;
        private String reportRecipients;
    }
}
