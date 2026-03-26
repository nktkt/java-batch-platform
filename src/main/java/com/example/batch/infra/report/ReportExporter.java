package com.example.batch.infra.report;

import com.example.batch.domain.model.ReportSummary;
import java.nio.file.Path;

public interface ReportExporter {

    Path export(Path outputDirectory, String fileName, ReportSummary summary);
}
