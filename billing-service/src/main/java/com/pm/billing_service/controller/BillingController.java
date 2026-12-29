package com.pm.billing_service.controller;

import java.util.List;
import java.util.UUID;

import com.pm.billing_service.dto.UpdateBillingAccountRequestDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.pm.billing_service.dto.BillingRequestDTO;
import com.pm.billing_service.dto.BillingResponseDTO;
import com.pm.billing_service.service.BillingService;
import com.pm.billing_service.dto.PagedResponseDTO;
import com.pm.billing_service.util.PaginationUtil;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.Set;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/billing-accounts")
@Validated
@Tag(name = "Billing", description = "APIs for managing billing accounts")
public class BillingController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "name",
            "email",
            "status",
            "accountType",
            "createdDate",
            "lastModifiedDate"
    );

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping
    @Operation(
            summary = "Get paginated billing accounts",
            description = "Retrieve billing accounts with pagination and sorting"
    )
    public ResponseEntity<PagedResponseDTO<BillingResponseDTO>>
    getAllBillingAccounts(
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
                billingService.getAllBillingAccounts(pageable)
        );
    }

    @GetMapping("/patient/{patientId}")
    @Operation(summary = "Get billing account by patient ID", description = "Retrieve a billing account for a specific patient")
    public ResponseEntity<BillingResponseDTO> getBillingAccountByPatientId(@PathVariable UUID patientId) {
        BillingResponseDTO billingAccount = billingService.getBillingAccountByPatientId(patientId);
        return ResponseEntity.ok().body(billingAccount);
    }

    @PostMapping
    @Operation(summary = "Create a new billing account", description = "Create a new billing account for a patient")
    public ResponseEntity<BillingResponseDTO> createBillingAccount(
            @Valid @RequestBody BillingRequestDTO billingRequestDTO) {
        BillingResponseDTO billingAccount = billingService.createBillingAccount(billingRequestDTO);
        return ResponseEntity.ok().body(billingAccount);
    }

    @PutMapping("/{id}")
    @Operation(
            summary = "Update billing account",
            description = "Update the account type of an existing billing account"
    )
    public ResponseEntity<BillingResponseDTO> updateBillingAccount(
            @PathVariable UUID id,
            @Valid @RequestBody
            UpdateBillingAccountRequestDTO requestDTO) {

        return ResponseEntity.ok(
                billingService.updateBillingAccount(id, requestDTO)
        );
    }

    @PatchMapping("/{id}/deactivate")
    @Operation(
            summary = "Deactivate billing account",
            description = "Deactivate a billing account while preserving financial history"
    )
    public ResponseEntity<BillingResponseDTO> deactivateBillingAccount(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                billingService.deactivateBillingAccount(id)
        );
    }

    @PatchMapping("/{id}/activate")
    @Operation(
            summary = "Activate billing account",
            description = "Reactivate an inactive billing account"
    )
    public ResponseEntity<BillingResponseDTO> activateBillingAccount(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                billingService.activateBillingAccount(id)
        );
    }
}
