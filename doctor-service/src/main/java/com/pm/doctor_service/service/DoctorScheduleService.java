package com.pm.doctor_service.service;

import com.pm.doctor_service.dto.DoctorScheduleRequestDTO;
import com.pm.doctor_service.dto.DoctorScheduleResponseDTO;
import com.pm.doctor_service.enums.DoctorStatus;
import com.pm.doctor_service.exception.*;
import com.pm.doctor_service.mapper.DoctorScheduleMapper;
import com.pm.doctor_service.model.Doctor;
import com.pm.doctor_service.model.DoctorSchedule;
import com.pm.doctor_service.repository.DoctorRepository;
import com.pm.doctor_service.repository.DoctorScheduleRepository;
import com.pm.doctor_service.dto.DoctorScheduleStatusRequestDTO;

import lombok.RequiredArgsConstructor;

import com.pm.doctor_service.dto.DoctorScheduleUpdateRequestDTO;

import java.time.DayOfWeek;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DoctorScheduleService {

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;

    @Transactional
    public DoctorScheduleResponseDTO createSchedule(
            UUID doctorId,
            DoctorScheduleRequestDTO request) {

        validateSchedule(
                request.startTime(),
                request.endTime(),
                request.slotDurationMinutes()
        );

        Doctor doctor = getActiveDoctorForUpdate(doctorId);

        boolean overlap =
                scheduleRepository.existsOverlappingSchedule(
                        doctorId,
                        request.dayOfWeek(),
                        request.startTime(),
                        request.endTime()
                );

        if (overlap) {
            throw new ScheduleOverlapException(
                    "Schedule overlaps an existing active schedule"
            );
        }

        DoctorSchedule schedule =
                DoctorScheduleMapper.toEntity(request, doctor);

        DoctorSchedule savedSchedule =
                scheduleRepository.saveAndFlush(schedule);

        return DoctorScheduleMapper.toDTO(savedSchedule);
    }

    private Doctor getActiveDoctorForUpdate(UUID doctorId) {

        Doctor doctor = doctorRepository
                .findByIdForUpdate(doctorId)
                .orElseThrow(() ->
                        new DoctorNotFoundException(
                                "Doctor not found with ID: " + doctorId
                        )
                );

        if (doctor.getStatus() == DoctorStatus.INACTIVE) {
            throw new InactiveDoctorException(
                    "Cannot manage schedules for an inactive doctor"
            );
        }

        return doctor;
    }

    private void validateSchedule(
            LocalTime startTime,
            LocalTime endTime,
            Integer slotDurationMinutes) {

        if (!startTime.isBefore(endTime)) {
            throw new InvalidScheduleException(
                    "Start time must be before end time"
            );
        }

        if (startTime.getSecond() != 0
                || endTime.getSecond() != 0
                || startTime.getNano() != 0
                || endTime.getNano() != 0) {

            throw new InvalidScheduleException(
                    "Schedule times must use whole minutes"
            );
        }

        if (slotDurationMinutes == null
                || slotDurationMinutes <= 0) {

            throw new InvalidScheduleException(
                    "Slot duration must be positive"
            );
        }

        long totalMinutes = Duration.between(
                startTime,
                endTime
        ).toMinutes();

        if (slotDurationMinutes > totalMinutes) {
            throw new InvalidScheduleException(
                    "Slot duration cannot exceed schedule duration"
            );
        }

        if (totalMinutes % slotDurationMinutes != 0) {
            throw new InvalidScheduleException(
                    "Schedule duration must be evenly divisible "
                            + "by slot duration"
            );
        }
    }

    private DoctorSchedule findScheduleById(
            UUID doctorId,
            UUID scheduleId) {

        return scheduleRepository.findById(scheduleId)
                .filter(schedule ->
                        schedule.getDoctor().getId().equals(doctorId))
                .orElseThrow(() ->
                        new ScheduleNotFoundException(
                                "Schedule not found for the given doctor"
                        )
                );
    }

    private void validateScheduleVersion(
            DoctorSchedule schedule,
            Long requestedVersion) {

        if (!schedule.getVersion().equals(requestedVersion)) {

            throw new DoctorVersionConflictException(
                    "Schedule has been modified. "
                            + "Please refresh and try again."
            );
        }
    }

    @Transactional
    public DoctorScheduleResponseDTO updateSchedule(
            UUID doctorId,
            UUID scheduleId,
            DoctorScheduleUpdateRequestDTO request) {

        validateSchedule(
                request.startTime(),
                request.endTime(),
                request.slotDurationMinutes()
        );

        getActiveDoctorForUpdate(doctorId);

        DoctorSchedule schedule = findScheduleById(
                doctorId,
                scheduleId
        );

        validateScheduleVersion(schedule, request.version());

        if (!schedule.isActive()) {
            throw new InvalidScheduleException(
                    "Cannot update an inactive schedule"
            );
        }

        boolean overlap = scheduleRepository
                .existsOverlappingScheduleExcludingId(
                        doctorId,
                        scheduleId,
                        request.dayOfWeek(),
                        request.startTime(),
                        request.endTime()
                );

        if (overlap) {
            throw new ScheduleOverlapException(
                    "Schedule overlaps an existing active schedule"
            );
        }

        DoctorScheduleMapper.updateEntity(schedule, request);

        scheduleRepository.flush();

        return DoctorScheduleMapper.toDTO(schedule);
    }

    @Transactional
    public DoctorScheduleResponseDTO deactivateSchedule(
            UUID doctorId,
            UUID scheduleId,
            DoctorScheduleStatusRequestDTO request) {

        getActiveDoctorForUpdate(doctorId);

        DoctorSchedule schedule = findScheduleById(
                doctorId,
                scheduleId
        );

        if (!schedule.isActive()) {
            return DoctorScheduleMapper.toDTO(schedule);
        }

        validateScheduleVersion(schedule, request.version());

        schedule.setActive(false);

        scheduleRepository.flush();

        return DoctorScheduleMapper.toDTO(schedule);
    }

    @Transactional
    public DoctorScheduleResponseDTO activateSchedule(
            UUID doctorId,
            UUID scheduleId,
            DoctorScheduleStatusRequestDTO request) {

        getActiveDoctorForUpdate(doctorId);

        DoctorSchedule schedule = findScheduleById(
                doctorId,
                scheduleId
        );

        if (schedule.isActive()) {
            return DoctorScheduleMapper.toDTO(schedule);
        }

        validateScheduleVersion(schedule, request.version());

        boolean overlap = scheduleRepository
                .existsOverlappingScheduleExcludingId(
                        doctorId,
                        scheduleId,
                        schedule.getDayOfWeek(),
                        schedule.getStartTime(),
                        schedule.getEndTime()
                );

        if (overlap) {
            throw new ScheduleOverlapException(
                    "Cannot activate schedule because it overlaps "
                            + "an existing active schedule"
            );
        }

        schedule.setActive(true);

        scheduleRepository.flush();

        return DoctorScheduleMapper.toDTO(schedule);
    }

    @Transactional(readOnly = true)
    public List<DoctorScheduleResponseDTO> getSchedules(
            UUID doctorId,
            DayOfWeek dayOfWeek) {

        if (!doctorRepository.existsById(doctorId)) {
            throw new DoctorNotFoundException(
                    "Doctor not found with ID: " + doctorId
            );
        }

        List<DoctorSchedule> schedules;

        if (dayOfWeek != null) {

            schedules = scheduleRepository
                    .findByDoctor_IdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(
                            doctorId,
                            dayOfWeek
                    );

        } else {

            schedules = scheduleRepository
                    .findByDoctor_IdAndActiveTrueOrderByStartTimeAsc(
                            doctorId
                    );
        }

        return schedules.stream()
                .map(DoctorScheduleMapper::toDTO)
                .toList();
    }
}