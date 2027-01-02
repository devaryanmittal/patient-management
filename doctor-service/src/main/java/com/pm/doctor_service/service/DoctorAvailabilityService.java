package com.pm.doctor_service.service;

import com.pm.doctor_service.dto.DoctorAvailabilityResponseDTO;
import com.pm.doctor_service.dto.DoctorSlotResponseDTO;
import com.pm.doctor_service.enums.DoctorStatus;
import com.pm.doctor_service.exception.DoctorNotFoundException;
import com.pm.doctor_service.exception.InactiveDoctorException;
import com.pm.doctor_service.model.Doctor;
import com.pm.doctor_service.model.DoctorSchedule;
import com.pm.doctor_service.model.DoctorUnavailability;
import com.pm.doctor_service.repository.DoctorRepository;
import com.pm.doctor_service.repository.DoctorScheduleRepository;
import com.pm.doctor_service.repository.DoctorUnavailabilityRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DoctorAvailabilityService {

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorUnavailabilityRepository unavailabilityRepository;

    @Value("${hospital.time-zone}")
    private String hospitalTimeZone;

    @Transactional(readOnly = true)
    public DoctorAvailabilityResponseDTO getAvailability(
            UUID doctorId,
            LocalDate date) {

        LocalDateTime now = LocalDateTime.now(
                ZoneId.of(hospitalTimeZone)
        );

        if (date.isBefore(now.toLocalDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot retrieve availability for a past date"
            );
        }

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() ->
                        new DoctorNotFoundException(
                                "Doctor not found with ID: " + doctorId
                        )
                );

        if (doctor.getStatus() == DoctorStatus.INACTIVE) {
            throw new InactiveDoctorException(
                    "Cannot retrieve availability for an inactive doctor"
            );
        }

        List<DoctorSchedule> schedules = scheduleRepository
                .findByDoctor_IdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(
                        doctorId,
                        date.getDayOfWeek()
                );

        LocalDateTime dayStart = date.atStartOfDay();

        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        List<DoctorUnavailability> leaves =
                unavailabilityRepository.findOverlappingUnavailability(
                        doctorId,
                        dayStart,
                        dayEnd
                );

        List<DoctorSlotResponseDTO> availableSlots = new ArrayList<>();

        for (DoctorSchedule schedule : schedules) {

            generateSlots(
                    schedule,
                    date,
                    now,
                    leaves,
                    availableSlots
            );
        }

        return new DoctorAvailabilityResponseDTO(
                doctor.getId(),
                doctor.getName(),
                date,
                availableSlots.size(),
                availableSlots
        );
    }

    private void generateSlots(
            DoctorSchedule schedule,
            LocalDate date,
            LocalDateTime now,
            List<DoctorUnavailability> leaves,
            List<DoctorSlotResponseDTO> availableSlots) {

        LocalDateTime currentStart =
                date.atTime(schedule.getStartTime());

        LocalDateTime shiftEnd =
                date.atTime(schedule.getEndTime());

        int slotDuration = schedule.getSlotDurationMinutes();

        if (slotDuration <= 0) {
            throw new IllegalStateException(
                    "Invalid stored slot duration"
            );
        }

        while (!currentStart.plusMinutes(slotDuration)
                .isAfter(shiftEnd)) {

            LocalDateTime currentEnd =
                    currentStart.plusMinutes(slotDuration);

            if (currentStart.isAfter(now)
                    && !overlapsLeave(
                    currentStart,
                    currentEnd,
                    leaves
            )) {

                availableSlots.add(
                        new DoctorSlotResponseDTO(
                                currentStart,
                                currentEnd
                        )
                );
            }

            currentStart = currentEnd;
        }
    }

    private boolean overlapsLeave(
            LocalDateTime slotStart,
            LocalDateTime slotEnd,
            List<DoctorUnavailability> leaves) {

        return leaves.stream().anyMatch(leave ->
                slotStart.isBefore(leave.getEndTime())
                        && slotEnd.isAfter(leave.getStartTime())
        );
    }
}