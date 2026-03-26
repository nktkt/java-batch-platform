package com.example.batch.common.logging;

public final class LogMaskingUtils {

    private LogMaskingUtils() {
    }

    public static String mask(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (value.length() <= 2) {
            return "**";
        }
        return value.substring(0, 1) + "*".repeat(Math.max(1, value.length() - 2)) + value.substring(value.length() - 1);
    }

    public static String maskName(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        return value.charAt(0) + "***";
    }
}
