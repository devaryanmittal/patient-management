package com.pm.billing_service.repository;

import com.pm.billing_service.enums.InvoiceStatus;
import com.pm.billing_service.model.Invoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository
        extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByBillingAccount_Id(UUID billingAccountId);

    @EntityGraph(attributePaths = "billingAccount")
    Page<Invoice> findByBillingAccount_PatientId(
            UUID patientId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "billingAccount")
    Page<Invoice> findByStatus(
            InvoiceStatus status,
            Pageable pageable
    );

    boolean existsByAppointmentId(UUID appointmentId);

    @Query(
            value = "SELECT nextval('invoice_number_seq')",
            nativeQuery = true
    )
    Long getNextInvoiceNumber();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id")
    Optional<Invoice> findByIdForUpdate(@Param("id") UUID id);
}