package com.pm.doctor_service.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.Instant;
import java.util.UUID;

public record DoctorScheduleResponseDTO(

        UUID id,
        UUID doctorId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        Integer slotDurationMinutes,
        boolean active,
        Long version,
        Instant createdAt,
        Instant updatedAt

) {
}