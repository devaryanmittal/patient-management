package com.pm.doctor_service.exception;

public class DoctorVersionConflictException extends RuntimeException {

    public DoctorVersionConflictException(String message) {
        super(message);
    }
}