package com.example.batch.repository;

import com.example.batch.domain.entity.CustomerDataStagingEntity;
import com.example.batch.domain.enums.ProcessingStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerDataStagingRepository extends JpaRepository<CustomerDataStagingEntity, Long> {

    long countByFileHistoryId(Long fileHistoryId);

    List<CustomerDataStagingEntity> findByFileHistoryIdAndProcessingStatus(Long fileHistoryId, ProcessingStatus processingStatus);
}
