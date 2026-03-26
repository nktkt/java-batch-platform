package com.example.batch.batch.listener;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.ChunkListener;
import org.springframework.batch.core.scope.context.ChunkContext;

@Slf4j
public class BatchChunkLoggingListener implements ChunkListener {

    @Override
    public void afterChunk(ChunkContext context) {
        var stepExecution = context.getStepContext().getStepExecution();
        log.info("チャンク完了 stepName={}, readCount={}, writeCount={}, skipCount={}, commitCount={}",
            stepExecution.getStepName(), stepExecution.getReadCount(), stepExecution.getWriteCount(),
            stepExecution.getSkipCount(), stepExecution.getCommitCount());
    }

    @Override
    public void afterChunkError(ChunkContext context) {
        var stepExecution = context.getStepContext().getStepExecution();
        log.warn("チャンク異常 stepName={}, rollbackCount={}", stepExecution.getStepName(), stepExecution.getRollbackCount());
    }
}
