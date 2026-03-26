package com.example.batch.infra.file;

import com.example.batch.common.exception.FatalSystemException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.springframework.stereotype.Component;

@Component
public class FileMoveService {

    public Path move(Path source, Path targetDirectory) {
        try {
            Files.createDirectories(targetDirectory);
            Path target = targetDirectory.resolve(source.getFileName()).normalize();
            return Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new FatalSystemException("ファイル移動に失敗しました。source=" + source + ", targetDir=" + targetDirectory, ex);
        }
    }
}
