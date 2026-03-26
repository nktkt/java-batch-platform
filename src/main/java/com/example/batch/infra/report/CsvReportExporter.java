package com.example.batch.infra.report;

import com.example.batch.common.exception.ReportOutputException;
import com.example.batch.domain.model.ReportSummary;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class CsvReportExporter implements ReportExporter {

    @Override
    public Path export(Path outputDirectory, String fileName, ReportSummary summary) {
        try {
            Files.createDirectories(outputDirectory);
            Path target = outputDirectory.resolve(fileName);
            String statusCounts = summary.statusCounts().entrySet().stream()
                .map(entry -> entry.getKey() + ":" + entry.getValue())
                .collect(Collectors.joining("|"));
            String content = """
                business_date,received_file_count,total_import_count,success_count,skip_count,error_count,db_insert_count,db_update_count,status_counts,amount_total,job_execution_id,output_at
                %s,%d,%d,%d,%d,%d,%d,%d,"%s",%s,%d,%s
                """.formatted(summary.businessDate(), summary.receivedFileCount(), summary.totalImportCount(), summary.successCount(),
                summary.skipCount(), summary.errorCount(), summary.dbInsertCount(), summary.dbUpdateCount(),
                statusCounts, summary.amountTotal(), summary.jobExecutionId(), summary.outputAt());
            Files.writeString(target, content, StandardCharsets.UTF_8);
            return target;
        } catch (IOException ex) {
            throw new ReportOutputException("CSVレポート出力に失敗しました。", ex);
        }
    }
}
