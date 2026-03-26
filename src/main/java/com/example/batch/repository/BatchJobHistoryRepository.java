package com.example.batch.repository;

import com.example.batch.domain.entity.BatchJobHistoryEntity;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchJobHistoryRepository extends JpaRepository<BatchJobHistoryEntity, Long> {

    List<BatchJobHistoryEntity> findByBusinessDateAndJobNameOrderByStartedAtDesc(LocalDate businessDate, String jobName);
}
