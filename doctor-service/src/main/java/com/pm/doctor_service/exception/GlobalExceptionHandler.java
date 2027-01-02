package com.pm.doctor_service.exception;

import com.pm.doctor_service.dto.ErrorResponseDTO;

import jakarta.servlet.http.HttpServletRequest;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<ErrorResponseDTO> buildErrorResponse(
            HttpStatus status,
            String errorCode,
            String message,
            HttpServletRequest request,
            Map<String, String> validationErrors) {

        ErrorResponseDTO response = new ErrorResponseDTO(
                Instant.now(),
                status.value(),
                errorCode,
                message,
                request.getRequestURI(),
                validationErrors
        );

        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(DoctorNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleDoctorNotFound(
            DoctorNotFoundException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                "DOCTOR_NOT_FOUND",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler(DoctorAlreadyExistsException.class)
    public ResponseEntity<ErrorResponseDTO> handleDoctorAlreadyExists(
            DoctorAlreadyExistsException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "DOCTOR_ALREADY_EXISTS",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler(InactiveDoctorException.class)
    public ResponseEntity<ErrorResponseDTO> handleInactiveDoctor(
            InactiveDoctorException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "INACTIVE_DOCTOR",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler({
            DoctorVersionConflictException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<ErrorResponseDTO> handleVersionConflict(
            Exception ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "OPTIMISTIC_LOCK_CONFLICT",
                "Record has been modified. Please refresh and try again.",
                request,
                null
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                ));

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_FAILED",
                "Request validation failed",
                request,
                errors
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrityViolation(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        Throwable cause = ex;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException violation) {

                String constraintName =
                        violation.getConstraintName();

                if ("uk_doctor_email".equals(constraintName)) {

                    return buildErrorResponse(
                            HttpStatus.CONFLICT,
                            "DOCTOR_ALREADY_EXISTS",
                            "Doctor with this email already exists",
                            request,
                            null
                    );
                }

                if ("uk_doctor_registration_number"
                        .equals(constraintName)) {

                    return buildErrorResponse(
                            HttpStatus.CONFLICT,
                            "DOCTOR_ALREADY_EXISTS",
                            "Doctor with this registration number already exists",
                            request,
                            null
                    );
                }
            }

            cause = cause.getCause();
        }

        return buildErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "DATABASE_ERROR",
                "An unexpected database error occurred",
                request,
                null
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidRequestBody(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_REQUEST_BODY",
                "Malformed JSON or invalid field value",
                request,
                null
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_PARAMETER",
                "Invalid value for parameter: " + ex.getName(),
                request,
                null
        );
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponseDTO> handleResponseStatus(
            ResponseStatusException ex,
            HttpServletRequest request) {

        HttpStatus status =
                HttpStatus.valueOf(ex.getStatusCode().value());

        return buildErrorResponse(
                status,
                status.name(),
                ex.getReason(),
                request,
                null
        );
    }

    @ExceptionHandler(ScheduleOverlapException.class)
    public ResponseEntity<ErrorResponseDTO> handleScheduleOverlap(
            ScheduleOverlapException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "SCHEDULE_OVERLAP",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler(InvalidScheduleException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidSchedule(
            InvalidScheduleException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_SCHEDULE",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler(ScheduleNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleScheduleNotFound(
            ScheduleNotFoundException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                "SCHEDULE_NOT_FOUND",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler(InvalidUnavailabilityException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidUnavailability(
            InvalidUnavailabilityException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_UNAVAILABILITY",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler(UnavailabilityOverlapException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnavailabilityOverlap(
            UnavailabilityOverlapException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.CONFLICT,
                "UNAVAILABILITY_OVERLAP",
                ex.getMessage(),
                request,
                null
        );
    }

    @ExceptionHandler(UnavailabilityNotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnavailabilityNotFound(
            UnavailabilityNotFoundException ex,
            HttpServletRequest request) {

        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                "UNAVAILABILITY_NOT_FOUND",
                ex.getMessage(),
                request,
                null
        );
    }
}