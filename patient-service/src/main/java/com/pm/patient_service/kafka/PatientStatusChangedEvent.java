package com.pm.patient_service.kafka;

import com.pm.patient_service.enums.PatientStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class PatientStatusChangedEvent {

    private final UUID eventId;

    private final UUID patientId;

    private final PatientStatus status;

    private final long statusVersion;

    private final Instant occurredAt;
}