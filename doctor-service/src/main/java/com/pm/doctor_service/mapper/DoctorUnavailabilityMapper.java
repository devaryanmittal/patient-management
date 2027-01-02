package com.pm.doctor_service.mapper;

import com.pm.doctor_service.dto.DoctorUnavailabilityRequestDTO;
import com.pm.doctor_service.dto.DoctorUnavailabilityResponseDTO;
import com.pm.doctor_service.model.Doctor;
import com.pm.doctor_service.model.DoctorUnavailability;

public class DoctorUnavailabilityMapper {

    private DoctorUnavailabilityMapper() {
    }

    public static DoctorUnavailability toEntity(
            DoctorUnavailabilityRequestDTO request,
            Doctor doctor) {

        DoctorUnavailability unavailability =
                new DoctorUnavailability();

        unavailability.setDoctor(doctor);
        unavailability.setStartTime(request.startTime());
        unavailability.setEndTime(request.endTime());
        unavailability.setReason(request.reason().trim());

        return unavailability;
    }

    public static DoctorUnavailabilityResponseDTO toDTO(
            DoctorUnavailability unavailability) {

        return new DoctorUnavailabilityResponseDTO(
                unavailability.getId(),
                unavailability.getDoctor().getId(),
                unavailability.getStartTime(),
                unavailability.getEndTime(),
                unavailability.getReason(),
                unavailability.isActive(),
                unavailability.getVersion(),
                unavailability.getCreatedAt(),
                unavailability.getUpdatedAt()
        );
    }
}