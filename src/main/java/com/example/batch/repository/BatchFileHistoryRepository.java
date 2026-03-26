package com.example.batch.repository;

import com.example.batch.domain.entity.BatchFileHistoryEntity;
import com.example.batch.domain.enums.FileProcessStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchFileHistoryRepository extends JpaRepository<BatchFileHistoryEntity, Long> {

    Optional<BatchFileHistoryEntity> findByFileHash(String fileHash);

    Optional<BatchFileHistoryEntity> findByFileName(String fileName);

    long countByBusinessDateAndStatus(java.time.LocalDate businessDate, FileProcessStatus status);
}
