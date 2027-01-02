package com.pm.doctor_service.repository;

import com.pm.doctor_service.model.DoctorUnavailability;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DoctorUnavailabilityRepository
        extends JpaRepository<DoctorUnavailability, UUID> {

    Optional<DoctorUnavailability> findByIdAndDoctor_Id(
            UUID id,
            UUID doctorId
    );

    @Query("""
            SELECT COUNT(u) > 0
            FROM DoctorUnavailability u
            WHERE u.doctor.id = :doctorId
            AND u.active = true
            AND u.startTime < :endTime
            AND u.endTime > :startTime
            """)
    boolean existsOverlappingUnavailability(
            @Param("doctorId") UUID doctorId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    @Query("""
            SELECT u
            FROM DoctorUnavailability u
            WHERE u.doctor.id = :doctorId
            AND u.active = true
            AND u.startTime < :endTime
            AND u.endTime > :startTime
            ORDER BY u.startTime ASC
            """)
    List<DoctorUnavailability> findOverlappingUnavailability(
            @Param("doctorId") UUID doctorId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}