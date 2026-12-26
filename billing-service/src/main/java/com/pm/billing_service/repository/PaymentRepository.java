package com.pm.billing_service.repository;

import com.pm.billing_service.enums.PaymentStatus;
import com.pm.billing_service.model.Invoice;
import com.pm.billing_service.model.Payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository
        extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByIdempotencyKey(UUID idempotencyKey);

    Optional<Payment> findByTransactionReference(
            String transactionReference
    );

    List<Payment> findByInvoice_Id(UUID invoiceId);

    List<Payment> findByInvoice_BillingAccount_PatientId(
            UUID patientId
    );

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.id = :invoiceId
            AND p.status = :status
            """)
    BigDecimal getTotalPaidAmount(
            @Param("invoiceId") UUID invoiceId,
            @Param("status") PaymentStatus status
    );

    @Query(
            value = "SELECT nextval('payment_transaction_seq')",
            nativeQuery = true
    )
    Long getNextTransactionNumber();
}