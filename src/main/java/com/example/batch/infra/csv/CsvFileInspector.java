package com.example.batch.infra.csv;

import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.exception.FileFormatException;
import com.example.batch.common.exception.ValidationException;
import com.example.batch.common.util.FileHashUtils;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CsvFileInspector {

    private final BatchPlatformProperties properties;
    private final Clock clock;

    public FileInspectionResult inspect(Path path) {
        validateFileName(path.getFileName().toString());
        validateFileReadable(path);

        Charset charset = Charset.forName(properties.getCsv().getCharset());
        List<String> header = new ArrayList<>();
        long recordCount = 0;

        try (BufferedReader bufferedReader = Files.newBufferedReader(path, charset);
             CSVReader csvReader = new CSVReader(bufferedReader)) {
            String[] readHeader = csvReader.readNext();
            if (readHeader == null) {
                throw new FileFormatException("CSVヘッダが存在しません。");
            }
            for (String value : readHeader) {
                header.add(value == null ? "" : value.trim());
            }
            String[] line;
            while ((line = csvReader.readNext()) != null) {
                recordCount++;
                if (recordCount > properties.getCsv().getMaxRecordCount()) {
                    throw new ValidationException("CSVレコード件数が上限を超過しました。");
                }
            }
        } catch (IOException ex) {
            throw new FileFormatException("CSVファイルの読込に失敗しました。文字コードまたは破損を確認してください。", ex);
        } catch (CsvValidationException ex) {
            throw new FileFormatException("CSVフォーマットが不正です。", ex);
        }

        return new FileInspectionResult(
            path,
            path.getFileName().toString(),
            safeSize(path),
            FileHashUtils.sha256(path),
            recordCount,
            header.equals(properties.getCsv().getExpectedHeader()),
            header,
            LocalDateTime.now(clock)
        );
    }

    public void validateFileName(String fileName) {
        Pattern pattern = Pattern.compile(properties.getCsv().getFilePattern());
        if (!pattern.matcher(fileName).matches()) {
            throw new ValidationException("ファイル名規約に違反しています。fileName=" + fileName);
        }
        if (!fileName.endsWith(".csv")) {
            throw new ValidationException("拡張子がcsvではありません。fileName=" + fileName);
        }
    }

    private void validateFileReadable(Path path) {
        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new ValidationException("入力ファイルが存在しません。path=" + path);
        }
        if (!Files.isReadable(path)) {
            throw new ValidationException("入力ファイルが読込不可です。path=" + path);
        }
        if (safeSize(path) == 0L) {
            throw new ValidationException("0バイトファイルは処理できません。path=" + path);
        }
    }

    private long safeSize(Path path) {
        try {
            return Files.size(path);
        } catch (IOException ex) {
            throw new FileFormatException("ファイルサイズ取得に失敗しました。", ex);
        }
    }
}
