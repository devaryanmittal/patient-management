package com.pm.billing_service.controller;

import com.pm.billing_service.dto.InvoiceRequestDTO;
import com.pm.billing_service.dto.InvoiceResponseDTO;
import com.pm.billing_service.enums.InvoiceStatus;
import com.pm.billing_service.service.InvoiceService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.pm.billing_service.dto.PagedResponseDTO;
import com.pm.billing_service.util.PaginationUtil;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Set;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/invoices")
@Tag(name = "Invoice", description = "Invoice Management APIs")
public class InvoiceController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "invoiceNumber",
            "totalAmount",
            "status",
            "dueDate",
            "createdDate",
            "lastModifiedDate"
    );

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping
    @Operation(summary = "Create a new invoice")
    public ResponseEntity<InvoiceResponseDTO> createInvoice(
            @Valid @RequestBody InvoiceRequestDTO request) {

        InvoiceResponseDTO response =
                invoiceService.createInvoice(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get invoice by ID")
    public ResponseEntity<InvoiceResponseDTO> getInvoiceById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                invoiceService.getInvoiceById(id)
        );
    }

    @GetMapping("/number/{invoiceNumber}")
    @Operation(summary = "Get invoice by invoice number")
    public ResponseEntity<InvoiceResponseDTO> getInvoiceByNumber(
            @PathVariable String invoiceNumber) {

        return ResponseEntity.ok(
                invoiceService.getInvoiceByNumber(invoiceNumber)
        );
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Get all invoices of a patient")
    public ResponseEntity<PagedResponseDTO<InvoiceResponseDTO>>
    getInvoicesByPatientId(
            @PathVariable UUID patientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdDate") String sortField,
            @RequestParam(defaultValue = "DESC") String direction) {

        Pageable pageable = PaginationUtil.createPageable(
                page,
                size,
                sortField,
                direction,
                ALLOWED_SORT_FIELDS
        );

        return ResponseEntity.ok(
                invoiceService.getInvoicesByPatientId(
                        patientId, pageable
                )
        );
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "Get invoices by status")
    public ResponseEntity<PagedResponseDTO<InvoiceResponseDTO>>
    getInvoicesByStatus(
            @PathVariable InvoiceStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdDate") String sortField,
            @RequestParam(defaultValue = "DESC") String direction) {

        Pageable pageable = PaginationUtil.createPageable(
                page,
                size,
                sortField,
                direction,
                ALLOWED_SORT_FIELDS
        );

        return ResponseEntity.ok(
                invoiceService.getInvoicesByStatus(status, pageable)
        );
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel a pending invoice")
    public ResponseEntity<InvoiceResponseDTO> cancelInvoice(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                invoiceService.cancelInvoice(id)
        );
    }
}