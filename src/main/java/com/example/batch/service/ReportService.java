package com.example.batch.service;

import com.example.batch.domain.model.ReportSummary;
import java.time.LocalDate;

public interface ReportService {

    ReportSummary aggregate(LocalDate businessDate, Long jobExecutionId);

    void output(LocalDate businessDate, Long jobExecutionId, String actorId);
}
