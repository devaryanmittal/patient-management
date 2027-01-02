package com.pm.doctor_service.dto;

import com.pm.doctor_service.enums.Specialization;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record DoctorUpdateRequestDTO(

        @NotBlank(message = "Doctor name is required")
        @Size(max = 100, message = "Name cannot exceed 100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 255, message = "Email cannot exceed 255 characters")
        String email,

        @NotBlank(message = "Phone number is required")
        @Pattern(
                regexp = "^\\+?[0-9]{10,15}$",
                message = "Invalid phone number"
        )
        String phone,

        @NotBlank(message = "Registration number is required")
        @Size(
                max = 50,
                message = "Registration number cannot exceed 50 characters"
        )
        String registrationNumber,

        @NotNull(message = "Specialization is required")
        Specialization specialization,

        @NotNull(message = "Experience is required")
        @Min(value = 0, message = "Experience cannot be negative")
        Integer experienceYears,

        @NotNull(message = "Consultation fee is required")
        @DecimalMin(
                value = "0.00",
                message = "Consultation fee cannot be negative"
        )
        @Digits(
                integer = 8,
                fraction = 2,
                message = "Invalid consultation fee"
        )
        BigDecimal consultationFee,

        @NotNull(message = "Version is required")
        @PositiveOrZero(message = "Version cannot be negative")
        Long version

) {
}