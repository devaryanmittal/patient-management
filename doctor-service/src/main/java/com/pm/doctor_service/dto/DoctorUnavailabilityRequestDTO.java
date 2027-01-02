package com.pm.doctor_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record DoctorUnavailabilityRequestDTO(

        @NotNull(message = "Start time is required")
        LocalDateTime startTime,

        @NotNull(message = "End time is required")
        LocalDateTime endTime,

        @NotBlank(message = "Reason is required")
        @Size(
                max = 255,
                message = "Reason cannot exceed 255 characters"
        )
        String reason

) {
}