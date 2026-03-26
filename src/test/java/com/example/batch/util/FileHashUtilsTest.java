package com.example.batch.util;

import com.example.batch.common.util.FileHashUtils;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileHashUtilsTest {

    @TempDir
    Path tempDir;

    @Test
    void sha256_shouldReturnExpectedHash() throws Exception {
        Path target = tempDir.resolve("sample.txt");
        Files.writeString(target, "batch-platform", StandardCharsets.UTF_8);

        String actual = FileHashUtils.sha256(target);

        assertEquals("6e08c82761a6435e83bb3f642ad4cea018d9186f0c421dbc75b859aa4e2a862f", actual);
    }
}
