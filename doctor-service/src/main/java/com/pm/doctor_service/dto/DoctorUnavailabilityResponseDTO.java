package com.pm.doctor_service.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record DoctorUnavailabilityResponseDTO(

        UUID id,
        UUID doctorId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String reason,
        boolean active,
        Long version,
        Instant createdAt,
        Instant updatedAt

) {
}