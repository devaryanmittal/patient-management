package com.pm.doctor_service.controller;

import com.pm.doctor_service.dto.DoctorAvailabilityResponseDTO;
import com.pm.doctor_service.service.DoctorAvailabilityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/doctors/{doctorId}/availability")
@Tag(
        name = "Doctor Availability",
        description = "APIs for calculating doctor working availability"
)
public class DoctorAvailabilityController {

    private final DoctorAvailabilityService availabilityService;

    @GetMapping
    @Operation(summary = "Get doctor availability for a specific date")
    public ResponseEntity<DoctorAvailabilityResponseDTO> getAvailability(
            @PathVariable UUID doctorId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        return ResponseEntity.ok(
                availabilityService.getAvailability(
                        doctorId,
                        date
                )
        );
    }
}