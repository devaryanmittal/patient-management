package com.pm.billing_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.pm.billing_service.enums.OutboxStatus;
import com.pm.billing_service.kafka.PaymentCompletedEvent;
import com.pm.billing_service.model.OutboxEvent;
import com.pm.billing_service.model.Payment;
import com.pm.billing_service.repository.OutboxRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class OutboxService {

    private final OutboxRepository outboxRepository;

    private final ObjectMapper objectMapper;

    public OutboxService(
            OutboxRepository outboxRepository,
            ObjectMapper objectMapper) {

        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void savePaymentCompletedEvent(Payment payment) {

        UUID eventId = UUID.randomUUID();

        PaymentCompletedEvent event =
                PaymentCompletedEvent.builder()
                        .eventId(eventId)
                        .paymentId(payment.getId())
                        .invoiceId(payment.getInvoice().getId())
                        .patientId(payment.getInvoice()
                                .getBillingAccount().getPatientId())
                        .appointmentId(payment.getInvoice()
                                .getAppointmentId())
                        .amount(payment.getAmount())
                        .paymentMethod(payment.getPaymentMethod())
                        .invoiceStatus(payment.getInvoice().getStatus())
                        .transactionReference(
                                payment.getTransactionReference())
                        .occurredAt(Instant.now())
                        .build();

        try {

            String payload =
                    objectMapper.writeValueAsString(event);

            OutboxEvent outboxEvent = new OutboxEvent();

            outboxEvent.setId(eventId);
            outboxEvent.setAggregateId(payment.getId());
            outboxEvent.setEventType("PAYMENT_COMPLETED");
            outboxEvent.setTopic("payment.completed");
            outboxEvent.setPayload(payload);
            outboxEvent.setStatus(OutboxStatus.PENDING);
            outboxEvent.setRetryCount(0);

            outboxRepository.save(outboxEvent);

        } catch (JsonProcessingException ex) {

            throw new IllegalStateException(
                    "Failed to serialize payment event", ex
            );
        }
    }
}