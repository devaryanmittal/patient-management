package com.pm.doctor_service.repository;

import com.pm.doctor_service.model.DoctorSchedule;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface DoctorScheduleRepository
        extends JpaRepository<DoctorSchedule, UUID> {

    List<DoctorSchedule>
    findByDoctor_IdAndActiveTrueOrderByStartTimeAsc(
            UUID doctorId
    );

    List<DoctorSchedule>
    findByDoctor_IdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(
            UUID doctorId,
            DayOfWeek dayOfWeek
    );

    @Query("""
            SELECT COUNT(s) > 0
            FROM DoctorSchedule s
            WHERE s.doctor.id = :doctorId
            AND s.dayOfWeek = :dayOfWeek
            AND s.active = true
            AND s.startTime < :endTime
            AND s.endTime > :startTime
            """)
    boolean existsOverlappingSchedule(
            @Param("doctorId") UUID doctorId,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    @Query("""
            SELECT COUNT(s) > 0
            FROM DoctorSchedule s
            WHERE s.doctor.id = :doctorId
            AND s.dayOfWeek = :dayOfWeek
            AND s.active = true
            AND s.id <> :scheduleId
            AND s.startTime < :endTime
            AND s.endTime > :startTime
            """)
    boolean existsOverlappingScheduleExcludingId(
            @Param("doctorId") UUID doctorId,
            @Param("scheduleId") UUID scheduleId,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );
}