package com.pm.doctor_service.dto;

import com.pm.doctor_service.enums.DoctorStatus;
import com.pm.doctor_service.enums.Specialization;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DoctorResponseDTO(

        UUID id,
        String name,
        String email,
        String phone,
        String registrationNumber,
        Specialization specialization,
        Integer experienceYears,
        BigDecimal consultationFee,
        DoctorStatus status,
        Instant createdAt,
        Instant updatedAt,
        Long version

) {
}