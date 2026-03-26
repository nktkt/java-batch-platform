package com.example.batch.common.constants;

public final class BatchConstants {

    public static final String CSV_IMPORT_JOB = "csvImportJob";
    public static final String CUSTOMER_UPSERT_JOB = "customerUpsertJob";
    public static final String DAILY_REPORT_JOB = "dailyReportJob";

    public static final String CONTEXT_FILE_HISTORY_ID = "fileHistoryId";
    public static final String CONTEXT_FILE_NAME = "fileName";
    public static final String CONTEXT_FILE_PATH = "filePath";
    public static final String CONTEXT_FILE_HASH = "fileHash";
    public static final String CONTEXT_FILE_TOTAL_COUNT = "fileTotalCount";
    public static final String CONTEXT_FILE_ERROR_PATH = "errorFilePath";
    public static final String CONTEXT_BUSINESS_DATE = "businessDate";
    public static final String CONTEXT_ACTOR_ID = "actorId";
    public static final String CONTEXT_JOB_HISTORY_ID = "jobHistoryId";
    public static final String CONTEXT_LOCK_ID = "lockId";
    public static final String CONTEXT_INSERT_COUNT = "insertCount";
    public static final String CONTEXT_UPDATE_COUNT = "updateCount";
    public static final String CONTEXT_NO_CHANGE_COUNT = "noChangeCount";

    public static final String PARAM_BUSINESS_DATE = "businessDate";
    public static final String PARAM_TARGET_FILE = "targetFile";
    public static final String PARAM_ACTOR_ID = "actorId";
    public static final String PARAM_REQUEST_ID = "requestId";
    public static final String PARAM_FILE_HISTORY_ID = "fileHistoryId";
    public static final String PARAM_EXECUTION_ID = "executionId";

    private BatchConstants() {
    }
}
