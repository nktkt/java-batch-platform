package com.example.batch.repository;

import com.example.batch.domain.entity.BatchStepHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchStepHistoryRepository extends JpaRepository<BatchStepHistoryEntity, Long> {
}
