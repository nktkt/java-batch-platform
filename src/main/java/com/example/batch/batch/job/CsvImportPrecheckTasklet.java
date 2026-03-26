package com.example.batch.batch.job;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.exception.FileFormatException;
import com.example.batch.common.exception.ValidationException;
import com.example.batch.common.util.PathSecurityUtils;
import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.infra.csv.CsvErrorFileWriter;
import com.example.batch.infra.csv.CsvFileInspector;
import com.example.batch.infra.csv.FileInspectionResult;
import com.example.batch.infra.file.DirectoryService;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.LockService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;

/**
 * CSV 取込前の運用統制チェックとロック取得を行う Tasklet。
 */
@RequiredArgsConstructor
public class CsvImportPrecheckTasklet implements Tasklet {

    private final BatchPlatformProperties properties;
    private final DirectoryService directoryService;
    private final CsvFileInspector csvFileInspector;
    private final FileHistoryService fileHistoryService;
    private final LockService lockService;
    private final CsvErrorFileWriter csvErrorFileWriter;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        if (properties.getProcessing().isMaintenanceMode()) {
            throw new ValidationException("メンテナンスモード中のためバッチ実行を停止しました。");
        }
        directoryService.ensureBaseDirectories();
        String targetFile = chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_TARGET_FILE);
        if (targetFile == null || targetFile.isBlank()) {
            throw new ValidationException("csvImportJob には targetFile パラメータが必要です。");
        }
        LocalDate businessDate = LocalDate.parse(chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_BUSINESS_DATE));
        String actorId = chunkContext.getStepContext().getStepExecution().getJobParameters().getString(BatchConstants.PARAM_ACTOR_ID);
        Path inputDirectory = Path.of(properties.getDirectories().getInput());
        Path targetPath = PathSecurityUtils.resolveSecure(inputDirectory, targetFile);
        if (!Files.exists(targetPath)) {
            throw new FileFormatException("入力ファイルが存在しません。file=" + targetFile);
        }
        FileInspectionResult inspectionResult = csvFileInspector.inspect(targetPath);
        if (!inspectionResult.headerValid()) {
            throw new FileFormatException("CSVヘッダが定義と一致しません。header=" + inspectionResult.header());
        }
        BatchFileHistoryEntity fileHistory = fileHistoryService.registerProcessingFile(inspectionResult, businessDate, actorId);
        Long lockId = lockService.acquire(BatchConstants.CSV_IMPORT_JOB, businessDate, targetFile,
            chunkContext.getStepContext().getStepExecution().getJobExecutionId(), actorId);
        Path errorFilePath = Path.of(properties.getDirectories().getWork())
            .resolve(targetFile.replace(".csv", "_error.csv"));
        csvErrorFileWriter.initialize(errorFilePath);

        var executionContext = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
        executionContext.putLong(BatchConstants.CONTEXT_FILE_HISTORY_ID, fileHistory.getId());
        executionContext.putString(BatchConstants.CONTEXT_FILE_NAME, targetFile);
        executionContext.putString(BatchConstants.CONTEXT_FILE_PATH, targetPath.toString());
        executionContext.putString(BatchConstants.CONTEXT_FILE_HASH, inspectionResult.fileHash());
        executionContext.putLong(BatchConstants.CONTEXT_FILE_TOTAL_COUNT, inspectionResult.recordCount());
        executionContext.putString(BatchConstants.CONTEXT_FILE_ERROR_PATH, errorFilePath.toString());
        executionContext.putString(BatchConstants.CONTEXT_BUSINESS_DATE, businessDate.toString());
        executionContext.putString(BatchConstants.CONTEXT_ACTOR_ID, actorId);
        executionContext.putLong(BatchConstants.CONTEXT_LOCK_ID, lockId);
        return RepeatStatus.FINISHED;
    }
}
