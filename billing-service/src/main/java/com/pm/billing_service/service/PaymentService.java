package com.pm.billing_service.service;

import com.pm.billing_service.dto.PaymentRequestDTO;
import com.pm.billing_service.dto.PaymentResponseDTO;
import com.pm.billing_service.enums.InvoiceStatus;
import com.pm.billing_service.enums.PaymentStatus;
import com.pm.billing_service.exception.IdempotencyConflictException;
import com.pm.billing_service.exception.InvalidInvoiceStateException;
import com.pm.billing_service.exception.InvalidPaymentAmountException;
import com.pm.billing_service.exception.InvoiceNotFoundException;
import com.pm.billing_service.exception.PaymentNotFoundException;
import com.pm.billing_service.mapper.PaymentMapper;
import com.pm.billing_service.model.Invoice;
import com.pm.billing_service.model.Payment;
import com.pm.billing_service.repository.InvoiceRepository;
import com.pm.billing_service.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pm.billing_service.dto.PagedResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    private final InvoiceRepository invoiceRepository;

    private final OutboxService outboxService;

    public PaymentService(
            PaymentRepository paymentRepository,
            InvoiceRepository invoiceRepository,
            OutboxService outboxService) {

        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.outboxService = outboxService;
    }

    // Generate transaction reference
    private String generateTransactionReference() {

        Long sequence =
                paymentRepository.getNextTransactionNumber();

        return String.format(
                "TXN-%d-%06d",
                Year.now().getValue(),
                sequence
        );
    }

    // Process simulated payment
    @Transactional
    public PaymentResponseDTO processPayment(
            PaymentRequestDTO request) {

        // Step 1: Fetch and lock the invoice
        Invoice invoice = invoiceRepository
                .findByIdForUpdate(request.getInvoiceId())
                .orElseThrow(() ->
                        new InvoiceNotFoundException(
                                "Invoice not found: "
                                        + request.getInvoiceId()
                        )
                );

        // Step 2: Check idempotency
        Optional<Payment> existingPayment =
                paymentRepository.findByIdempotencyKey(
                        request.getIdempotencyKey()
                );

        if (existingPayment.isPresent()) {

            Payment payment = existingPayment.get();

            validateIdempotency(payment, request);

            return PaymentMapper.toDTO(payment);
        }

        // Step 3: Validate invoice status
        validateInvoiceStatus(invoice);

        // Step 4: Calculate total successful payments
        BigDecimal totalPaid =
                paymentRepository.getTotalPaidAmount(
                        invoice.getId(),
                        PaymentStatus.SUCCESS
                );

        // Step 5: Calculate outstanding balance
        BigDecimal outstandingBalance =
                invoice.getTotalAmount().subtract(totalPaid);

        // Step 6: Validate payment amount
        validatePaymentAmount(
                request.getAmount(),
                outstandingBalance
        );

        // Step 7: Generate transaction reference
        String transactionReference =
                generateTransactionReference();

        // Step 8: Convert DTO to entity
        Payment payment = PaymentMapper.toEntity(
                request,
                invoice,
                transactionReference
        );

        // Step 9: Simulate successful payment
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaymentDate(LocalDateTime.now());

        // Step 10: Save payment
        Payment savedPayment =
                paymentRepository.saveAndFlush(payment);

        // Step 11: Calculate remaining balance
        BigDecimal remainingBalance =
                outstandingBalance.subtract(request.getAmount());

        // Step 12: Update invoice status
        updateInvoiceStatus(invoice, remainingBalance);

// Save payment event in outbox
        outboxService.savePaymentCompletedEvent(savedPayment);

        // Step 13: Return response
        return PaymentMapper.toDTO(savedPayment);
    }

    // Validate duplicate payment requests
    private void validateIdempotency(
            Payment existingPayment,
            PaymentRequestDTO request) {

        boolean sameInvoice = existingPayment.getInvoice()
                .getId()
                .equals(request.getInvoiceId());

        boolean sameAmount = existingPayment.getAmount()
                .compareTo(request.getAmount()) == 0;

        boolean samePaymentMethod =
                existingPayment.getPaymentMethod()
                        == request.getPaymentMethod();

        if (!sameInvoice || !sameAmount || !samePaymentMethod) {

            throw new IdempotencyConflictException(
                    "Idempotency key already used with "
                            + "different payment details"
            );
        }
    }

    // Validate invoice status
    private void validateInvoiceStatus(Invoice invoice) {

        if (invoice.getStatus() == InvoiceStatus.PAID) {

            throw new InvalidInvoiceStateException(
                    "Invoice is already fully paid"
            );
        }

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {

            throw new InvalidInvoiceStateException(
                    "Cannot make payment for a cancelled invoice"
            );
        }
    }

    // Validate payment amount
    private void validatePaymentAmount(
            BigDecimal amount,
            BigDecimal outstandingBalance) {

        if (amount == null ||
                amount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new InvalidPaymentAmountException(
                    "Payment amount must be greater than zero"
            );
        }

        if (amount.compareTo(outstandingBalance) > 0) {

            throw new InvalidPaymentAmountException(
                    "Payment amount exceeds outstanding balance: "
                            + outstandingBalance
            );
        }
    }

    // Update invoice status
    private void updateInvoiceStatus(
            Invoice invoice,
            BigDecimal remainingBalance) {

        if (remainingBalance.compareTo(BigDecimal.ZERO) == 0) {

            invoice.setStatus(InvoiceStatus.PAID);

        } else {

            invoice.setStatus(InvoiceStatus.PARTIALLY_PAID);
        }
    }

    // Get payment by ID
    @Transactional(readOnly = true)
    public PaymentResponseDTO getPaymentById(UUID id) {

        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() ->
                        new PaymentNotFoundException(
                                "Payment not found: " + id
                        )
                );

        return PaymentMapper.toDTO(payment);
    }

    // Get payment by transaction reference
    @Transactional(readOnly = true)
    public PaymentResponseDTO getPaymentByTransactionReference(
            String transactionReference) {

        Payment payment = paymentRepository
                .findByTransactionReference(transactionReference)
                .orElseThrow(() ->
                        new PaymentNotFoundException(
                                "Payment not found: "
                                        + transactionReference
                        )
                );

        return PaymentMapper.toDTO(payment);
    }

    // Get payment history for an invoice
    @Transactional(readOnly = true)
    public PagedResponseDTO<PaymentResponseDTO>
    getPaymentsByInvoiceId(UUID invoiceId, Pageable pageable) {

        Page<PaymentResponseDTO> payments = paymentRepository
                .findByInvoice_Id(invoiceId, pageable)
                .map(PaymentMapper::toDTO);

        return new PagedResponseDTO<>(payments);
    }

    // Get payment history for a patient
    @Transactional(readOnly = true)
    public PagedResponseDTO<PaymentResponseDTO>
    getPaymentsByPatientId(UUID patientId, Pageable pageable) {

        Page<PaymentResponseDTO> payments = paymentRepository
                .findByInvoice_BillingAccount_PatientId(
                        patientId, pageable
                )
                .map(PaymentMapper::toDTO);

        return new PagedResponseDTO<>(payments);
    }

    // Calculate outstanding balance
    @Transactional(readOnly = true)
    public BigDecimal getOutstandingBalance(UUID invoiceId) {

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() ->
                        new InvoiceNotFoundException(
                                "Invoice not found: " + invoiceId
                        )
                );

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            return BigDecimal.ZERO;
        }

        BigDecimal totalPaid =
                paymentRepository.getTotalPaidAmount(
                        invoiceId,
                        PaymentStatus.SUCCESS
                );

        return invoice.getTotalAmount().subtract(totalPaid);
    }
}