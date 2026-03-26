package com.example.batch.infra.csv;

import com.example.batch.common.exception.FatalSystemException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.springframework.stereotype.Component;

@Component
public class CsvErrorFileWriter {

    public void initialize(Path path) {
        try {
            Files.createDirectories(path.getParent());
            if (!Files.exists(path)) {
                Files.writeString(path, "line_number,error_type,field_name,raw_record,message%n".formatted(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
            }
        } catch (IOException ex) {
            throw new FatalSystemException("エラーファイル初期化に失敗しました。path=" + path, ex);
        }
    }

    public void append(Path path, Integer lineNumber, String errorType, String fieldName, String rawRecord, String message) {
        try {
            String sanitized = rawRecord == null ? "" : rawRecord.replace("\n", " ").replace("\r", " ");
            String line = "%s,%s,%s,\"%s\",\"%s\"%n"
                .formatted(lineNumber == null ? "" : lineNumber, errorType, fieldName == null ? "" : fieldName,
                    sanitized.replace("\"", "'"), message.replace("\"", "'"));
            Files.writeString(path, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            throw new FatalSystemException("エラーファイル追記に失敗しました。path=" + path, ex);
        }
    }
}
