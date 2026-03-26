package com.example.batch.infra.csv;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

public record FileInspectionResult(
    Path path,
    String fileName,
    long fileSize,
    String fileHash,
    long recordCount,
    boolean headerValid,
    List<String> header,
    LocalDateTime receivedAt
) {
}
