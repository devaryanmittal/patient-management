package com.pm.doctor_service.exception;

public class InvalidUnavailabilityException
        extends RuntimeException {

    public InvalidUnavailabilityException(String message) {
        super(message);
    }
}