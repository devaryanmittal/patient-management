package com.pm.doctor_service.controller;

import com.pm.doctor_service.dto.DoctorRequestDTO;
import com.pm.doctor_service.dto.DoctorResponseDTO;
import com.pm.doctor_service.dto.DoctorStatusRequestDTO;
import com.pm.doctor_service.dto.DoctorUpdateRequestDTO;
import com.pm.doctor_service.service.DoctorService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.pm.doctor_service.dto.PagedDoctorResponseDTO;
import com.pm.doctor_service.enums.DoctorStatus;
import com.pm.doctor_service.enums.Specialization;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/doctors")
@RequiredArgsConstructor
@Tag(
        name = "Doctor",
        description = "APIs for managing doctor profiles"
)
public class DoctorController {

    private final DoctorService doctorService;

    @PostMapping
    @Operation(summary = "Register a new doctor")
    public ResponseEntity<DoctorResponseDTO> registerDoctor(
            @Valid @RequestBody DoctorRequestDTO request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(doctorService.registerDoctor(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get doctor by ID")
    public ResponseEntity<DoctorResponseDTO> getDoctorById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                doctorService.getDoctorById(id)
        );
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update doctor profile")
    public ResponseEntity<DoctorResponseDTO> updateDoctor(
            @PathVariable UUID id,
            @Valid @RequestBody DoctorUpdateRequestDTO request) {

        return ResponseEntity.ok(
                doctorService.updateDoctor(id, request)
        );
    }

    @PatchMapping("/{id}/activate")
    @Operation(summary = "Activate doctor")
    public ResponseEntity<DoctorResponseDTO> activateDoctor(
            @PathVariable UUID id,
            @Valid @RequestBody DoctorStatusRequestDTO request) {

        return ResponseEntity.ok(
                doctorService.activateDoctor(id, request)
        );
    }

    @PatchMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate doctor")
    public ResponseEntity<DoctorResponseDTO> deactivateDoctor(
            @PathVariable UUID id,
            @Valid @RequestBody DoctorStatusRequestDTO request) {

        return ResponseEntity.ok(
                doctorService.deactivateDoctor(id, request)
        );
    }

    @GetMapping
    @Operation(summary = "Search doctors with filters and pagination")
    public ResponseEntity<PagedDoctorResponseDTO> getDoctors(

            @RequestParam(required = false)
            String name,

            @RequestParam(required = false)
            Specialization specialization,

            @RequestParam(required = false)
            Integer minExperience,

            @RequestParam(required = false)
            BigDecimal minFee,

            @RequestParam(required = false)
            BigDecimal maxFee,

            @RequestParam(required = false)
            DoctorStatus status,

            @RequestParam(defaultValue = "1")
            int page,

            @RequestParam(defaultValue = "10")
            int size,

            @RequestParam(defaultValue = "name")
            String sortField,

            @RequestParam(defaultValue = "asc")
            String sort) {

        return ResponseEntity.ok(
                doctorService.getDoctors(
                        name,
                        specialization,
                        minExperience,
                        minFee,
                        maxFee,
                        status,
                        page,
                        size,
                        sortField,
                        sort
                )
        );
    }
}