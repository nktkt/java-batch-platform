package com.example.batch.common.util;

import com.example.batch.common.exception.FatalSystemException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class FileHashUtils {

    private FileHashUtils() {
    }

    public static String sha256(Path path) {
        try (InputStream inputStream = Files.newInputStream(path)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                digest.update(buffer, 0, length);
            }
            return HexUtils.toHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new FatalSystemException("ファイルハッシュ算出に失敗しました。path=" + path, ex);
        }
    }
}
