package com.example.batch.repository;

import com.example.batch.domain.entity.RecordErrorHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecordErrorHistoryRepository extends JpaRepository<RecordErrorHistoryEntity, Long> {

    long countByFileHistoryId(Long fileHistoryId);
}
