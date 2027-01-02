package com.pm.doctor_service.exception;

public class ScheduleOverlapException extends RuntimeException {

    public ScheduleOverlapException(String message) {
        super(message);
    }
}