package com.pm.billing_service.kafka;

import com.pm.billing_service.enums.InvoiceStatus;
import com.pm.billing_service.enums.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class PaymentCompletedEvent {

    private final UUID eventId;

    private final UUID paymentId;

    private final UUID invoiceId;

    private final UUID patientId;

    private final UUID appointmentId;

    private final BigDecimal amount;

    private final PaymentMethod paymentMethod;

    private final InvoiceStatus invoiceStatus;

    private final String transactionReference;

    private final Instant occurredAt;
}