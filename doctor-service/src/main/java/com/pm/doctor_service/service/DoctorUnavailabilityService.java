package com.pm.doctor_service.service;

import com.pm.doctor_service.dto.*;
import com.pm.doctor_service.enums.DoctorStatus;
import com.pm.doctor_service.exception.*;
import com.pm.doctor_service.mapper.DoctorUnavailabilityMapper;
import com.pm.doctor_service.model.Doctor;
import com.pm.doctor_service.model.DoctorUnavailability;
import com.pm.doctor_service.repository.DoctorRepository;
import com.pm.doctor_service.repository.DoctorUnavailabilityRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DoctorUnavailabilityService {

    private final DoctorRepository doctorRepository;

    private final DoctorUnavailabilityRepository
            unavailabilityRepository;

    @Value("${hospital.time-zone}")
    private String hospitalTimeZone;

    @Transactional
    public DoctorUnavailabilityResponseDTO createUnavailability(
            UUID doctorId,
            DoctorUnavailabilityRequestDTO request) {

        validateTimeRange(
                request.startTime(),
                request.endTime()
        );

        Doctor doctor = getDoctorForUpdate(doctorId);

        if (doctor.getStatus() == DoctorStatus.INACTIVE) {

            throw new InactiveDoctorException(
                    "Cannot create leave for an inactive doctor"
            );
        }

        LocalDateTime currentTime = LocalDateTime.now(
                ZoneId.of(hospitalTimeZone)
        );

        if (request.startTime().isBefore(currentTime)) {

            throw new InvalidUnavailabilityException(
                    "Leave cannot start in the past"
            );
        }

        boolean overlap = unavailabilityRepository
                .existsOverlappingUnavailability(
                        doctorId,
                        request.startTime(),
                        request.endTime()
                );

        if (overlap) {
            throw new UnavailabilityOverlapException(
                    "Leave overlaps an existing active leave period"
            );
        }

        DoctorUnavailability unavailability =
                DoctorUnavailabilityMapper.toEntity(
                        request,
                        doctor
                );

        DoctorUnavailability savedUnavailability =
                unavailabilityRepository.saveAndFlush(
                        unavailability
                );

        return DoctorUnavailabilityMapper.toDTO(
                savedUnavailability
        );
    }

    @Transactional(readOnly = true)
    public List<DoctorUnavailabilityResponseDTO>
    getUnavailability(
            UUID doctorId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        validateTimeRange(startTime, endTime);

        if (!doctorRepository.existsById(doctorId)) {

            throw new DoctorNotFoundException(
                    "Doctor not found with ID: " + doctorId
            );
        }

        return unavailabilityRepository
                .findOverlappingUnavailability(
                        doctorId,
                        startTime,
                        endTime
                )
                .stream()
                .map(DoctorUnavailabilityMapper::toDTO)
                .toList();
    }

    @Transactional
    public DoctorUnavailabilityResponseDTO cancelUnavailability(
            UUID doctorId,
            UUID unavailabilityId,
            DoctorUnavailabilityCancelRequestDTO request) {

        getDoctorForUpdate(doctorId);

        DoctorUnavailability unavailability =
                unavailabilityRepository
                        .findByIdAndDoctor_Id(
                                unavailabilityId,
                                doctorId
                        )
                        .orElseThrow(() ->
                                new UnavailabilityNotFoundException(
                                        "Leave record not found for this doctor"
                                )
                        );

        if (!unavailability.isActive()) {
            return DoctorUnavailabilityMapper.toDTO(
                    unavailability
            );
        }

        if (!unavailability.getVersion()
                .equals(request.version())) {

            throw new DoctorVersionConflictException(
                    "Leave record has been modified. "
                            + "Please refresh and try again."
            );
        }

        LocalDateTime currentTime = LocalDateTime.now(
                ZoneId.of(hospitalTimeZone)
        );

        if (!unavailability.getEndTime().isAfter(currentTime)) {

            throw new InvalidUnavailabilityException(
                    "Cannot cancel a completed leave period"
            );
        }

        unavailability.setActive(false);

        unavailabilityRepository.flush();

        return DoctorUnavailabilityMapper.toDTO(
                unavailability
        );
    }

    private Doctor getDoctorForUpdate(UUID doctorId) {

        return doctorRepository.findByIdForUpdate(doctorId)
                .orElseThrow(() ->
                        new DoctorNotFoundException(
                                "Doctor not found with ID: " + doctorId
                        )
                );
    }

    private void validateTimeRange(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        if (startTime == null || endTime == null
                || !startTime.isBefore(endTime)) {

            throw new InvalidUnavailabilityException(
                    "Start time must be before end time"
            );
        }
    }
}