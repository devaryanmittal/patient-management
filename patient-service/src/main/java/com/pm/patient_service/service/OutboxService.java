package com.pm.patient_service.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pm.patient_service.enums.OutboxStatus;
import com.pm.patient_service.kafka.PatientStatusChangedEvent;
import com.pm.patient_service.model.OutboxEvent;
import com.pm.patient_service.model.Patient;
import com.pm.patient_service.repository.OutboxRepository;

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
    public void savePatientStatusChangedEvent(Patient patient) {

        UUID eventId = UUID.randomUUID();

        PatientStatusChangedEvent event =
                PatientStatusChangedEvent.builder()
                        .eventId(eventId)
                        .patientId(patient.getId())
                        .status(patient.getStatus())
                        .statusVersion(patient.getStatusVersion())
                        .occurredAt(Instant.now())
                        .build();

        try {

            String payload =
                    objectMapper.writeValueAsString(event);

            OutboxEvent outboxEvent = new OutboxEvent();

            outboxEvent.setId(eventId);
            outboxEvent.setAggregateId(patient.getId());
            outboxEvent.setEventType("PATIENT_STATUS_CHANGED");
            outboxEvent.setTopic("patient.status.changed");
            outboxEvent.setPayload(payload);
            outboxEvent.setStatus(OutboxStatus.PENDING);

            outboxRepository.save(outboxEvent);

        } catch (JsonProcessingException ex) {

            throw new IllegalStateException(
                    "Failed to serialize patient status event",
                    ex
            );
        }
    }
}