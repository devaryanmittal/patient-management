package com.pm.billing_service.repository;

import com.pm.billing_service.enums.InvoiceStatus;
import com.pm.billing_service.model.Invoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository
        extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByBillingAccount_Id(UUID billingAccountId);

    List<Invoice> findByBillingAccount_PatientId(UUID patientId);

    List<Invoice> findByStatus(InvoiceStatus status);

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