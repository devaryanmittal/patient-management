package com.pm.billing_service.dto;

import com.pm.billing_service.enums.PaymentMethod;
import com.pm.billing_service.enums.PaymentStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class PaymentResponseDTO {

    private final UUID id;

    private final UUID invoiceId;

    private final String invoiceNumber;

    private final BigDecimal amount;

    private final PaymentMethod paymentMethod;

    private final PaymentStatus status;

    private final String transactionReference;

    private final UUID idempotencyKey;

    private final LocalDateTime paymentDate;

    private final LocalDateTime createdDate;

    private final LocalDateTime lastModifiedDate;
}