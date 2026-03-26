package com.example.batch.batch.writer;

import com.example.batch.domain.model.StagingCustomerRecord;
import com.example.batch.infra.db.StagingJdbcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;

/**
 * 検証済みデータをステージングへ一括投入する Writer。
 */
@RequiredArgsConstructor
public class StagingCustomerRecordWriter implements ItemWriter<StagingCustomerRecord> {

    private final StagingJdbcRepository stagingJdbcRepository;
    private final Long fileHistoryId;
    private final Long jobExecutionId;
    private final String actorId;

    @Override
    public void write(Chunk<? extends StagingCustomerRecord> chunk) {
        stagingJdbcRepository.insert(fileHistoryId, jobExecutionId, actorId, chunk.getItems());
    }
}
