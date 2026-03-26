package com.example.batch.service.impl;

import com.example.batch.batch.config.BatchPlatformProperties;
import com.example.batch.common.constants.BatchConstants;
import com.example.batch.common.util.PathSecurityUtils;
import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.domain.model.JobLaunchRequest;
import com.example.batch.infra.csv.CsvFileInspector;
import com.example.batch.service.BatchOrchestrationService;
import com.example.batch.service.FileHistoryService;
import com.example.batch.service.JobLaunchService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class BatchOrchestrationServiceImpl implements BatchOrchestrationService {

    private final BatchPlatformProperties properties;
    private final CsvFileInspector csvFileInspector;
    private final JobLaunchService jobLaunchService;
    private final FileHistoryService fileHistoryService;

    @Override
    public void runDailyPipeline(LocalDate businessDate, String actorId) {
        Path inputDirectory = Path.of(properties.getDirectories().getInput());
        List<Path> targets = scanTargets(inputDirectory);
        for (Path target : targets) {
            String fileName = target.getFileName().toString();
            csvFileInspector.validateFileName(fileName);
            jobLaunchService.run(new JobLaunchRequest(BatchConstants.CSV_IMPORT_JOB, businessDate, actorId, fileName, null, null));
            BatchFileHistoryEntity fileHistory = fileHistoryService.findRequiredByFileName(fileName);
            jobLaunchService.run(new JobLaunchRequest(BatchConstants.CUSTOMER_UPSERT_JOB, businessDate, actorId, fileName, fileHistory.getId(), null));
        }
        jobLaunchService.run(new JobLaunchRequest(BatchConstants.DAILY_REPORT_JOB, businessDate, actorId, null, null, null));
        log.info("日次パイプライン実行要求を投入しました。businessDate={}, fileCount={}", businessDate, targets.size());
    }

    private List<Path> scanTargets(Path inputDirectory) {
        try (var stream = Files.list(inputDirectory)) {
            return stream
                .filter(Files::isRegularFile)
                .map(path -> PathSecurityUtils.resolveSecure(inputDirectory, path.getFileName().toString()))
                .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                .toList();
        } catch (IOException ex) {
            throw new IllegalStateException("入力ディレクトリ走査に失敗しました。dir=" + inputDirectory, ex);
        }
    }
}
