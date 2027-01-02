package com.pm.doctor_service.exception;

public class UnavailabilityNotFoundException
        extends RuntimeException {

    public UnavailabilityNotFoundException(String message) {
        super(message);
    }
}