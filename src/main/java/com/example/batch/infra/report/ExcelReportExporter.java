package com.example.batch.infra.report;

import com.example.batch.common.exception.ReportOutputException;
import com.example.batch.domain.model.ReportSummary;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class ExcelReportExporter implements ReportExporter {

    @Override
    public Path export(Path outputDirectory, String fileName, ReportSummary summary) {
        try {
            Files.createDirectories(outputDirectory);
            Path target = outputDirectory.resolve(fileName);
            try (XSSFWorkbook workbook = new XSSFWorkbook();
                 OutputStream outputStream = Files.newOutputStream(target)) {
                XSSFSheet sheet = workbook.createSheet("summary");
                int rowIndex = 0;
                rowIndex = write(sheet, rowIndex, "business_date", summary.businessDate().toString());
                rowIndex = write(sheet, rowIndex, "received_file_count", String.valueOf(summary.receivedFileCount()));
                rowIndex = write(sheet, rowIndex, "total_import_count", String.valueOf(summary.totalImportCount()));
                rowIndex = write(sheet, rowIndex, "success_count", String.valueOf(summary.successCount()));
                rowIndex = write(sheet, rowIndex, "skip_count", String.valueOf(summary.skipCount()));
                rowIndex = write(sheet, rowIndex, "error_count", String.valueOf(summary.errorCount()));
                rowIndex = write(sheet, rowIndex, "db_insert_count", String.valueOf(summary.dbInsertCount()));
                rowIndex = write(sheet, rowIndex, "db_update_count", String.valueOf(summary.dbUpdateCount()));
                rowIndex = write(sheet, rowIndex, "amount_total", summary.amountTotal().toPlainString());
                rowIndex = write(sheet, rowIndex, "job_execution_id", String.valueOf(summary.jobExecutionId()));
                write(sheet, rowIndex, "output_at", summary.outputAt().toString());
                workbook.write(outputStream);
            }
            return target;
        } catch (IOException ex) {
            throw new ReportOutputException("Excelレポート出力に失敗しました。", ex);
        }
    }

    private int write(XSSFSheet sheet, int rowIndex, String key, String value) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(0).setCellValue(key);
        row.createCell(1).setCellValue(value);
        return rowIndex + 1;
    }
}
