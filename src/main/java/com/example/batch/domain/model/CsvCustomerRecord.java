package com.example.batch.domain.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CsvCustomerRecord(
    @NotBlank @Size(max = 50) String recordId,
    @NotBlank @Size(max = 30) String customerCode,
    @NotBlank @Size(max = 120) String name,
    @NotNull @DecimalMin("0.00") BigDecimal amount,
    @NotBlank @Pattern(regexp = "ACTIVE|HOLD|CLOSED") String status,
    @NotNull LocalDateTime updatedAt
) {
}
