package com.pm.billing_service.kafka;

import com.pm.billing_service.enums.PatientStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class PatientStatusChangedEvent {

    private UUID eventId;

    private UUID patientId;

    private PatientStatus status;

    private Long statusVersion;

    private Instant occurredAt;
}