package com.pm.doctor_service.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DoctorAvailabilityResponseDTO(

        UUID doctorId,
        String doctorName,
        LocalDate date,
        int totalSlots,
        List<DoctorSlotResponseDTO> slots

) {
}