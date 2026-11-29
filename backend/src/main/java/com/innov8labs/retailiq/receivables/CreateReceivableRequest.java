package com.innov8labs.retailiq.receivables;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReceivableRequest(
        @NotBlank @Size(max = 80) String invoiceNumber,
        @Size(max = 160) String customerName,
        @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
        @NotNull LocalDate dueDate) {
}
