package com.pm.billing_service.repository;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;

import com.pm.billing_service.model.BillingAccount;

public interface BillingAccountRepository extends JpaRepository<BillingAccount, UUID> {

    Optional<BillingAccount> findByPatientId(UUID patientId);

    boolean existsByPatientId(UUID patientId);

    boolean existsByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT b FROM BillingAccount b
    WHERE b.id = :id
    """)
    Optional<BillingAccount> findByIdForUpdate(
            @Param("id") UUID id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT b FROM BillingAccount b
    WHERE b.patientId = :patientId
    """)
    Optional<BillingAccount> findByPatientIdForUpdate(
            @Param("patientId") UUID patientId
    );
}
