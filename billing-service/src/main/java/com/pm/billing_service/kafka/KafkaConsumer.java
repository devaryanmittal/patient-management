package com.pm.billing_service.kafka;

import com.pm.billing_service.dto.BillingRequestDTO;
import com.pm.billing_service.exception.BillingAccountAlreadyExistsException;
import com.pm.billing_service.service.BillingService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(KafkaConsumer.class);

    private final BillingService billingService;

    public KafkaConsumer(BillingService billingService) {
        this.billingService = billingService;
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

        try {
            billingService.createBillingAccount(request);
            log.info("Billing account created for patient ID: {}",
                    event.getPatientId());

        } catch (BillingAccountAlreadyExistsException ex) {
            log.info("Duplicate event skipped for patient ID: {}",
                    event.getPatientId());
        }
    }
}