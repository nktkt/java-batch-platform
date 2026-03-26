package com.example.batch.batch.writer;

import com.example.batch.common.constants.BatchConstants;
import com.example.batch.domain.model.StagingCustomerRecord;
import com.example.batch.infra.db.CustomerDataJdbcRepository;
import com.example.batch.infra.db.StagingJdbcRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.StepExecutionListener;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;

/**
 * ステージングから本テーブルへ冪等 upsert する Writer。
 */
@RequiredArgsConstructor
public class CustomerUpsertWriter implements ItemWriter<StagingCustomerRecord>, StepExecutionListener {

    private final CustomerDataJdbcRepository customerDataJdbcRepository;
    private final StagingJdbcRepository stagingJdbcRepository;
    private final Long fileHistoryId;
    private final String actorId;
    private StepExecution stepExecution;
    private int insertCount;
    private int updateCount;
    private int noChangeCount;

    @Override
    public void beforeStep(StepExecution stepExecution) {
        this.stepExecution = stepExecution;
    }

    @Override
    public void write(Chunk<? extends StagingCustomerRecord> chunk) {
        List<? extends StagingCustomerRecord> items = chunk.getItems();
        CustomerDataJdbcRepository.UpsertResult result = customerDataJdbcRepository.upsert(new ArrayList<>(items), fileHistoryId, actorId);
        List<String> allRecordIds = items.stream().map(StagingCustomerRecord::recordId).toList();
        List<String> noChangeRecordIds = result.getNoChangeRecordIds();
        List<String> appliedRecordIds = allRecordIds.stream().filter(id -> !noChangeRecordIds.contains(id)).toList();
        stagingJdbcRepository.markApplied(fileHistoryId, appliedRecordIds);
        stagingJdbcRepository.markSkipped(fileHistoryId, noChangeRecordIds);
        insertCount += result.getInsertCount();
        updateCount += result.getUpdateCount();
        noChangeCount += result.getNoChangeCount();
    }

    @Override
    public org.springframework.batch.core.ExitStatus afterStep(StepExecution stepExecution) {
        stepExecution.getJobExecution().getExecutionContext().putInt(BatchConstants.CONTEXT_INSERT_COUNT, insertCount);
        stepExecution.getJobExecution().getExecutionContext().putInt(BatchConstants.CONTEXT_UPDATE_COUNT, updateCount);
        stepExecution.getJobExecution().getExecutionContext().putInt(BatchConstants.CONTEXT_NO_CHANGE_COUNT, noChangeCount);
        return stepExecution.getExitStatus();
    }
}
