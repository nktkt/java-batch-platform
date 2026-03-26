package com.example.batch.repository;

import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.domain.enums.FileProcessStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class BatchFileHistoryRepositoryIntegrationTest extends PostgreSqlTestContainerSupport {

    @Autowired
    private BatchFileHistoryRepository repository;

    @Test
    void save_shouldPersistFileHistory() {
        BatchFileHistoryEntity entity = new BatchFileHistoryEntity();
        entity.setBusinessDate(LocalDate.of(2026, 3, 26));
        entity.setFileName("CUST_UPDATE_20260326010101.csv");
        entity.setFileHash("hash01");
        entity.setFileSize(100L);
        entity.setTotalRecordCount(2);
        entity.setHeaderValid(true);
        entity.setReceivedAt(LocalDateTime.now());
        entity.setStatus(FileProcessStatus.PROCESSING);
        entity.setSourcePath("/tmp/input.csv");
        entity.setActorId("tester");
        entity.setCreatedBy("tester");
        entity.setUpdatedBy("tester");

        BatchFileHistoryEntity saved = repository.save(entity);

        assertEquals("CUST_UPDATE_20260326010101.csv", repository.findById(saved.getId()).orElseThrow().getFileName());
    }
}
