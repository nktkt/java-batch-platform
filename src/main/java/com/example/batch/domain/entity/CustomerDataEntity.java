package com.example.batch.domain.entity;

import com.example.batch.domain.enums.CustomerStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "customer_data")
public class CustomerDataEntity extends AbstractAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String customerCode;
    private String name;
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private CustomerStatus status;

    private String sourceRecordId;
    private LocalDateTime sourceUpdatedAt;
    private Long lastFileHistoryId;
    private boolean deleted;
}
