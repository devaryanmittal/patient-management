package com.pm.doctor_service.repository;

import com.pm.doctor_service.model.Doctor;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DoctorRepository
        extends JpaRepository<Doctor, UUID>,
        JpaSpecificationExecutor<Doctor> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRegistrationNumberIgnoreCase(
            String registrationNumber);

    boolean existsByEmailIgnoreCaseAndIdNot(
            String email, UUID id);

    boolean existsByRegistrationNumberIgnoreCaseAndIdNot(
            String registrationNumber, UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT d FROM Doctor d
        WHERE d.id = :id
        """)
    Optional<Doctor> findByIdForUpdate(
            @Param("id") UUID id
    );
}