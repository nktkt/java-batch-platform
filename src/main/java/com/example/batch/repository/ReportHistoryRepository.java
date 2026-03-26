package com.example.batch.repository;

import com.example.batch.domain.entity.ReportHistoryEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportHistoryRepository extends JpaRepository<ReportHistoryEntity, Long> {

    Optional<ReportHistoryEntity> findFirstByBusinessDateOrderByOutputAtDesc(LocalDate businessDate);
}
