package com.pm.billing_service.controller;

import com.pm.billing_service.dto.PaymentRequestDTO;
import com.pm.billing_service.dto.PaymentResponseDTO;
import com.pm.billing_service.service.PaymentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/payments")
@Tag(name = "Payment", description = "Payment Management APIs")
public class PaymentController {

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
    public ResponseEntity<List<PaymentResponseDTO>>
    getPaymentsByInvoiceId(@PathVariable UUID invoiceId) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByInvoiceId(invoiceId)
        );
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Get payment history for a patient")
    public ResponseEntity<List<PaymentResponseDTO>>
    getPaymentsByPatientId(@PathVariable UUID patientId) {

        return ResponseEntity.ok(
                paymentService.getPaymentsByPatientId(patientId)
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