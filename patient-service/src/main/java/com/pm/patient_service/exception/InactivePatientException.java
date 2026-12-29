package com.pm.patient_service.exception;

public class InactivePatientException extends RuntimeException {

    public InactivePatientException(String message) {
        super(message);
    }
}