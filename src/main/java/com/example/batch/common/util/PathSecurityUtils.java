package com.example.batch.common.util;

import com.example.batch.common.exception.ValidationException;
import java.nio.file.Path;

public final class PathSecurityUtils {

    private PathSecurityUtils() {
    }

    public static Path resolveSecure(Path baseDir, String fileName) {
        Path normalized = baseDir.resolve(fileName).normalize();
        if (!normalized.startsWith(baseDir.normalize())) {
            throw new ValidationException("不正なファイルパスが指定されました。");
        }
        return normalized;
    }
}
