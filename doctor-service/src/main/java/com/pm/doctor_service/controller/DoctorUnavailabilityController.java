package com.pm.doctor_service.controller;

import com.pm.doctor_service.dto.DoctorUnavailabilityRequestDTO;
import com.pm.doctor_service.dto.DoctorUnavailabilityResponseDTO;
import com.pm.doctor_service.dto.DoctorUnavailabilityCancelRequestDTO;
import com.pm.doctor_service.service.DoctorUnavailabilityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/doctors/{doctorId}/unavailability")
@Tag(
        name = "Doctor Unavailability",
        description = "APIs for managing doctor leave and unavailability"
)
public class DoctorUnavailabilityController {

    private final DoctorUnavailabilityService unavailabilityService;

    @PostMapping
    @Operation(summary = "Create doctor unavailability")
    public ResponseEntity<DoctorUnavailabilityResponseDTO>
    createUnavailability(
            @PathVariable UUID doctorId,
            @Valid @RequestBody DoctorUnavailabilityRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(unavailabilityService.createUnavailability(
                        doctorId, request
                ));
    }

    @GetMapping
    @Operation(summary = "Get active leave records within a time range")
    public ResponseEntity<List<DoctorUnavailabilityResponseDTO>>
    getUnavailability(
            @PathVariable UUID doctorId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startTime,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endTime) {

        return ResponseEntity.ok(
                unavailabilityService.getUnavailability(
                        doctorId,
                        startTime,
                        endTime
                )
        );
    }

    @PatchMapping("/{unavailabilityId}/cancel")
    @Operation(summary = "Cancel doctor unavailability")
    public ResponseEntity<DoctorUnavailabilityResponseDTO>
    cancelUnavailability(
            @PathVariable UUID doctorId,
            @PathVariable UUID unavailabilityId,
            @Valid @RequestBody DoctorUnavailabilityCancelRequestDTO request) {

        return ResponseEntity.ok(
                unavailabilityService.cancelUnavailability(
                        doctorId,
                        unavailabilityId,
                        request
                )
        );
    }
}