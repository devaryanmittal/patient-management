package com.pm.doctor_service.exception;

public class UnavailabilityOverlapException
        extends RuntimeException {

    public UnavailabilityOverlapException(String message) {
        super(message);
    }
}