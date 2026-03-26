package com.example.batch.repository;

import com.example.batch.domain.entity.JobExecutionLockEntity;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobExecutionLockRepository extends JpaRepository<JobExecutionLockEntity, Long> {

    Optional<JobExecutionLockEntity> findByJobNameAndBusinessDateAndTargetFileName(String jobName, LocalDate businessDate, String targetFileName);
}
