package com.pm.doctor_service.dto;

import java.time.LocalDateTime;

public record DoctorSlotResponseDTO(

        LocalDateTime startTime,
        LocalDateTime endTime

) {
}