package com.example.batch.service;

import com.example.batch.common.exception.DuplicateFileException;
import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.infra.csv.FileInspectionResult;
import com.example.batch.repository.BatchFileHistoryRepository;
import com.example.batch.service.impl.FileHistoryServiceImpl;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class FileHistoryServiceImplTest {

    private BatchFileHistoryRepository repository;
    private FileHistoryService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(BatchFileHistoryRepository.class);
        service = new FileHistoryServiceImpl(repository, Clock.fixed(Instant.parse("2026-03-26T00:00:00Z"), ZoneId.of("Asia/Tokyo")));
    }

    @Test
    void registerProcessingFile_shouldRejectDuplicateHash() {
        FileInspectionResult inspectionResult = new FileInspectionResult(
            Path.of("/tmp/CUST_UPDATE_20260326010101.csv"),
            "CUST_UPDATE_20260326010101.csv",
            10L,
            "hash",
            1L,
            true,
            List.of("record_id"),
            java.time.LocalDateTime.now()
        );
        when(repository.findByFileHash("hash")).thenReturn(Optional.of(new BatchFileHistoryEntity()));

        assertThrows(DuplicateFileException.class,
            () -> service.registerProcessingFile(inspectionResult, LocalDate.of(2026, 3, 26), "tester"));
    }
}
