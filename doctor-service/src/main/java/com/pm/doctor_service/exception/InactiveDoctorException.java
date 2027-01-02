package com.pm.doctor_service.exception;

public class InactiveDoctorException extends RuntimeException {

    public InactiveDoctorException(String message) {
        super(message);
    }
}