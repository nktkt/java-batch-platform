package com.example.batch.infra.csv;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.exception.FileFormatException;
import com.example.batch.domain.model.RawCsvRecord;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.Setter;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.item.ItemStreamException;
import org.springframework.batch.item.ItemStreamReader;

/**
 * OpenCSV を用いて 1 行ずつ安全に読む Reader。
 */
public class OpenCsvCustomerRecordReader implements ItemStreamReader<RawCsvRecord> {

    private static final String CONTEXT_CURRENT_LINE = "csv.currentLine";

    private final Charset charset;

    @Setter
    private Path path;

    private BufferedReader bufferedReader;
    private CSVReader csvReader;
    private int currentLine;
    private boolean opened;

    public OpenCsvCustomerRecordReader(BatchPlatformProperties properties) {
        this.charset = Charset.forName(properties.getCsv().getCharset());
    }

    @Override
    public RawCsvRecord read() {
        ensureOpen();
        try {
            String[] line = csvReader.readNext();
            if (line == null) {
                return null;
            }
            currentLine++;
            return new RawCsvRecord(currentLine, line);
        } catch (IOException | CsvValidationException ex) {
            throw new FileFormatException("CSVレコード読込中にエラーが発生しました。line=" + currentLine, ex);
        }
    }

    @Override
    public void open(ExecutionContext executionContext) throws ItemStreamException {
        try {
            if (path == null) {
                throw new ItemStreamException("入力ファイルが設定されていません。");
            }
            bufferedReader = Files.newBufferedReader(path, charset);
            csvReader = new CSVReader(bufferedReader);
            csvReader.readNext();
            currentLine = 1;
            int restartLine = executionContext.containsKey(CONTEXT_CURRENT_LINE)
                ? executionContext.getInt(CONTEXT_CURRENT_LINE)
                : 1;
            while (currentLine < restartLine) {
                if (csvReader.readNext() == null) {
                    break;
                }
                currentLine++;
            }
            opened = true;
        } catch (IOException | CsvValidationException ex) {
            throw new ItemStreamException("CSV Reader 初期化に失敗しました。", ex);
        }
    }

    @Override
    public void update(ExecutionContext executionContext) throws ItemStreamException {
        executionContext.putInt(CONTEXT_CURRENT_LINE, currentLine);
    }

    @Override
    public void close() throws ItemStreamException {
        opened = false;
        try {
            if (csvReader != null) {
                csvReader.close();
            }
            if (bufferedReader != null) {
                bufferedReader.close();
            }
        } catch (IOException ex) {
            throw new ItemStreamException("CSV Reader 終了処理に失敗しました。", ex);
        }
    }

    private void ensureOpen() {
        if (!opened) {
            throw new IllegalStateException("Reader が open されていません。");
        }
    }
}
