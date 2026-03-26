package com.example.batch.repository;

import com.example.batch.domain.entity.CustomerDataEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerDataRepository extends JpaRepository<CustomerDataEntity, Long> {

    Optional<CustomerDataEntity> findByCustomerCodeAndDeletedFalse(String customerCode);
}
