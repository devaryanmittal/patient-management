package com.pm.doctor_service.controller;

import com.pm.doctor_service.dto.DoctorScheduleRequestDTO;
import com.pm.doctor_service.dto.DoctorScheduleResponseDTO;
import com.pm.doctor_service.dto.DoctorScheduleStatusRequestDTO;
import com.pm.doctor_service.dto.DoctorScheduleUpdateRequestDTO;
import com.pm.doctor_service.service.DoctorScheduleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/doctors/{doctorId}/schedules")
@RequiredArgsConstructor
@Tag(
        name = "Doctor Schedule",
        description = "APIs for managing doctor working schedules"
)
public class DoctorScheduleController {

    private final DoctorScheduleService scheduleService;

    @PostMapping
    @Operation(summary = "Create a doctor schedule")
    public ResponseEntity<DoctorScheduleResponseDTO> createSchedule(
            @PathVariable UUID doctorId,
            @Valid @RequestBody DoctorScheduleRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduleService.createSchedule(
                        doctorId, request
                ));
    }

    @GetMapping
    @Operation(summary = "Get active doctor schedules")
    public ResponseEntity<List<DoctorScheduleResponseDTO>> getSchedules(
            @PathVariable UUID doctorId,
            @RequestParam(required = false) DayOfWeek dayOfWeek) {

        return ResponseEntity.ok(
                scheduleService.getSchedules(
                        doctorId, dayOfWeek
                )
        );
    }

    @PutMapping("/{scheduleId}")
    @Operation(summary = "Update a doctor schedule")
    public ResponseEntity<DoctorScheduleResponseDTO> updateSchedule(
            @PathVariable UUID doctorId,
            @PathVariable UUID scheduleId,
            @Valid @RequestBody DoctorScheduleUpdateRequestDTO request) {

        return ResponseEntity.ok(
                scheduleService.updateSchedule(
                        doctorId, scheduleId, request
                )
        );
    }

    @PatchMapping("/{scheduleId}/deactivate")
    @Operation(summary = "Deactivate a schedule")
    public ResponseEntity<DoctorScheduleResponseDTO> deactivateSchedule(
            @PathVariable UUID doctorId,
            @PathVariable UUID scheduleId,
            @Valid @RequestBody DoctorScheduleStatusRequestDTO request) {

        return ResponseEntity.ok(
                scheduleService.deactivateSchedule(
                        doctorId, scheduleId, request
                )
        );
    }

    @PatchMapping("/{scheduleId}/activate")
    @Operation(summary = "Activate a schedule")
    public ResponseEntity<DoctorScheduleResponseDTO> activateSchedule(
            @PathVariable UUID doctorId,
            @PathVariable UUID scheduleId,
            @Valid @RequestBody DoctorScheduleStatusRequestDTO request) {

        return ResponseEntity.ok(
                scheduleService.activateSchedule(
                        doctorId, scheduleId, request
                )
        );
    }
}