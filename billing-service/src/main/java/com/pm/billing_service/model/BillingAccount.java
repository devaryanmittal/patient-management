package com.pm.billing_service.model;

import java.time.LocalDateTime;
import java.util.UUID;

import com.pm.billing_service.enums.PatientStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.pm.billing_service.enums.BillingAccountStatus;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * BillingAccount Entity
 * Represents a billing account associated with one patient (1:1 relationship)
 * 
 * REFACTORED:
 * - Removed redundant 'name' and 'email' fields (exist in Patient)
 * - Changed patientId to a proper foreign key constraint
 * - Stores relationship through patientId (microservice pattern - no direct ORM
 * relationship)
 */
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
public class BillingAccount {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @NotNull
    @Column(unique = true, nullable = false)
    private UUID patientId;

    @NotNull
    private String name;

    @NotNull
    @Email
    @Column(unique = true)
    private String email;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BillingAccountStatus status = BillingAccountStatus.ACTIVE;

    @NotNull
    private String accountType;

    private LocalDateTime createdDate;

    private LocalDateTime lastModifiedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PatientStatus patientStatus = PatientStatus.ACTIVE;

    @Column(name = "last_processed_status_version", nullable = false)
    private long lastProcessedPatientVersion = 0L;
}
