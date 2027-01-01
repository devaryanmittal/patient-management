package com.pm.billing_service.kafka;

import com.pm.billing_service.dto.BillingRequestDTO;
import com.pm.billing_service.exception.BillingAccountAlreadyExistsException;
import com.pm.billing_service.service.BillingService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.Set;

@Service
public class KafkaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaConsumer.class);

    private final BillingService billingService;
    private final Validator validator;

    public KafkaConsumer(
            BillingService billingService,
            Validator validator) {

        this.billingService = billingService;
        this.validator = validator;
    }

    @KafkaListener(
            topics = "patient.created",
            groupId = "billing-group"
    )
    public void consumePatientCreatedEvent(KafkaEvent event) {

        log.info("Received patient.created event for patient ID: {}",
                event.getPatientId());

        BillingRequestDTO request = new BillingRequestDTO();

        request.setPatientId(event.getPatientId());
        request.setName(event.getName());
        request.setEmail(event.getEmail());
        request.setAccountType("STANDARD");
        validateRequest(request);

        try {
            billingService.createBillingAccount(request);
            log.info("Billing account created for patient ID: {}",
                    event.getPatientId());

        } catch (BillingAccountAlreadyExistsException ex) {
            log.info("Duplicate event skipped for patient ID: {}",
                    event.getPatientId());
        }
    }

    private void validateRequest(BillingRequestDTO request) {

        Set<ConstraintViolation<BillingRequestDTO>> violations =
                validator.validate(request);

        if (!violations.isEmpty()) {

            log.warn(
                    "Invalid patient event. Violation count: {}",
                    violations.size()
            );

            throw new IllegalArgumentException(
                    "Invalid patient event"
            );
        }
    }

    @KafkaListener(
            topics = "patient.status.changed",
            groupId = "billing-patient-status-group",
            properties = {
                    "spring.json.value.default.type="
                            + "com.pm.billing_service.kafka.PatientStatusChangedEvent",
                    "spring.json.use.type.headers=false",
                    "auto.offset.reset=earliest"
            }
    )
    public void consumePatientStatusChangedEvent(
            PatientStatusChangedEvent event) {

        log.info("Received patient.status.changed event");

        billingService.processPatientStatusChangedEvent(event);
    }

    @KafkaListener(
            topics = "patient.updated",
            groupId = "billing-patient-update-group",
            properties = {
                    "spring.json.value.default.type="
                            + "com.pm.billing_service.kafka.KafkaEvent",
                    "spring.json.use.type.headers=false",
                    "auto.offset.reset=earliest"
            }
    )
    public void consumePatientUpdatedEvent(KafkaEvent event) {

        if (event == null) {
            throw new IllegalArgumentException(
                    "Patient update event cannot be null"
            );
        }

        BillingRequestDTO request = new BillingRequestDTO();

        request.setPatientId(event.getPatientId());
        request.setName(event.getName());
        request.setEmail(event.getEmail());

        validateRequest(request);

        billingService.processPatientUpdatedEvent(event);
    }
}