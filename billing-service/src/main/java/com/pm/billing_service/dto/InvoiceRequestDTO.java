package com.pm.billing_service.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class InvoiceRequestDTO {

    @NotNull(message = "Billing account ID is required")
    private UUID billingAccountId;

    private UUID appointmentId;

    @NotNull(message = "Invoice amount is required")
    @Positive(message = "Invoice amount must be greater than zero")
    @Digits(integer = 10, fraction = 2,
            message = "Invalid invoice amount")
    private BigDecimal totalAmount;

    @NotNull(message = "Due date is required")
    @FutureOrPresent(message = "Due date cannot be in the past")
    private LocalDate dueDate;
}