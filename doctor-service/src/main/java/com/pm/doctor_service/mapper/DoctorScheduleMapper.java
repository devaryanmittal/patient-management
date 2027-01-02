package com.pm.doctor_service.mapper;

import com.pm.doctor_service.dto.DoctorScheduleRequestDTO;
import com.pm.doctor_service.dto.DoctorScheduleResponseDTO;
import com.pm.doctor_service.dto.DoctorScheduleUpdateRequestDTO;
import com.pm.doctor_service.model.Doctor;
import com.pm.doctor_service.model.DoctorSchedule;

public class DoctorScheduleMapper {

    private DoctorScheduleMapper() {
    }

    public static DoctorSchedule toEntity(
            DoctorScheduleRequestDTO request,
            Doctor doctor) {

        DoctorSchedule schedule = new DoctorSchedule();

        schedule.setDoctor(doctor);
        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setSlotDurationMinutes(
                request.slotDurationMinutes()
        );

        return schedule;
    }

    public static DoctorScheduleResponseDTO toDTO(
            DoctorSchedule schedule) {

        return new DoctorScheduleResponseDTO(
                schedule.getId(),
                schedule.getDoctor().getId(),
                schedule.getDayOfWeek(),
                schedule.getStartTime(),
                schedule.getEndTime(),
                schedule.getSlotDurationMinutes(),
                schedule.isActive(),
                schedule.getVersion(),
                schedule.getCreatedAt(),
                schedule.getUpdatedAt()
        );
    }

    public static void updateEntity(
            DoctorSchedule schedule,
            DoctorScheduleUpdateRequestDTO request) {

        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setSlotDurationMinutes(
                request.slotDurationMinutes()
        );
    }
}