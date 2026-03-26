package com.example.batch.common.logging;

import org.slf4j.MDC;

public final class MdcUtils {

    private MdcUtils() {
    }

    public static void put(String key, Object value) {
        if (value != null) {
            MDC.put(key, String.valueOf(value));
        }
    }

    public static void clearBatchContext() {
        MDC.remove("executionId");
        MDC.remove("jobName");
        MDC.remove("businessDate");
    }
}
