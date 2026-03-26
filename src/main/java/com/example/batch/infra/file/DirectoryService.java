package com.example.batch.infra.file;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.exception.FatalSystemException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DirectoryService {

    private final BatchPlatformProperties properties;

    public void ensureBaseDirectories() {
        ensure(Path.of(properties.getDirectories().getInput()));
        ensure(Path.of(properties.getDirectories().getWork()));
        ensure(Path.of(properties.getDirectories().getArchive()));
        ensure(Path.of(properties.getDirectories().getError()));
        ensure(Path.of(properties.getDirectories().getReport()));
        ensure(Path.of(properties.getDirectories().getTemp()));
        ensure(Path.of(properties.getDirectories().getLog()));
    }

    public void ensure(Path path) {
        try {
            Files.createDirectories(path);
        } catch (IOException ex) {
            throw new FatalSystemException("ディレクトリ生成に失敗しました。path=" + path, ex);
        }
    }
}
