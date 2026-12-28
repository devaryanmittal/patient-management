package com.pm.billing_service.controller;

import com.pm.billing_service.dto.PaymentRequestDTO;
import com.pm.billing_service.dto.PaymentResponseDTO;
import com.pm.billing_service.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.pm.billing_service.dto.PagedResponseDTO;
import com.pm.billing_service.util.PaginationUtil;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Set;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/payments")
@Tag(name = "Payment", description = "Payment Management APIs")
public class PaymentController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "paymentDate",
            "amount",
            "status",
            "paymentMethod",
            "transactionReference",
            "createdDate"
    );

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @Operation(summary = "Process a simulated payment")
    public ResponseEntity<PaymentResponseDTO> processPayment(
            @Valid @RequestBody PaymentRequestDTO request) {

        return ResponseEntity.ok(
                paymentService.processPayment(request)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment by ID")
    public ResponseEntity<PaymentResponseDTO> getPaymentById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                paymentService.getPaymentById(id)
        );
    }

    @GetMapping("/transaction/{transactionReference}")
    @Operation(summary = "Get payment by transaction reference")
    public ResponseEntity<PaymentResponseDTO>
    getPaymentByTransactionReference(
            @PathVariable String transactionReference) {

        return ResponseEntity.ok(
                paymentService.getPaymentByTransactionReference(
                        transactionReference
                )
        );
    }

    @GetMapping("/invoice/{invoiceId}")
    @Operation(summary = "Get payment history for an invoice")
    public ResponseEntity<PagedResponseDTO<PaymentResponseDTO>>
    getPaymentsByInvoiceId(
            @PathVariable UUID invoiceId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(defaultValue = "paymentDate")
            String sortField,

            @RequestParam(defaultValue = "DESC")
            String direction) {

        Pageable pageable = PaginationUtil.createPageable(
                page,
                size,
                sortField,
                direction,
                ALLOWED_SORT_FIELDS
        );

        return ResponseEntity.ok(
                paymentService.getPaymentsByInvoiceId(
                        invoiceId, pageable
                )
        );
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Get payment history for a patient")
    public ResponseEntity<PagedResponseDTO<PaymentResponseDTO>>
    getPaymentsByPatientId(
            @PathVariable UUID patientId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(defaultValue = "paymentDate")
            String sortField,

            @RequestParam(defaultValue = "DESC")
            String direction) {

        Pageable pageable = PaginationUtil.createPageable(
                page,
                size,
                sortField,
                direction,
                ALLOWED_SORT_FIELDS
        );

        return ResponseEntity.ok(
                paymentService.getPaymentsByPatientId(
                        patientId, pageable
                )
        );
    }

    @GetMapping("/invoice/{invoiceId}/balance")
    @Operation(summary = "Get outstanding invoice balance")
    public ResponseEntity<BigDecimal> getOutstandingBalance(
            @PathVariable UUID invoiceId) {

        return ResponseEntity.ok(
                paymentService.getOutstandingBalance(invoiceId)
        );
    }
}