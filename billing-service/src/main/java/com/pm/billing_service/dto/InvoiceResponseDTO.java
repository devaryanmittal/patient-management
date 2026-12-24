package com.pm.billing_service.dto;

import com.pm.billing_service.enums.InvoiceStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class InvoiceResponseDTO {

    private final UUID id;

    private final String invoiceNumber;

    private final UUID billingAccountId;

    private final UUID patientId;

    private final UUID appointmentId;

    private final BigDecimal totalAmount;

    private final InvoiceStatus status;

    private final LocalDate dueDate;

    private final LocalDateTime createdDate;

    private final LocalDateTime lastModifiedDate;
}