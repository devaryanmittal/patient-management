package com.pm.billing_service.exception;

import java.util.HashMap;
import java.util.Map;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;


@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String IDEMPOTENCY_CONSTRAINT =
            "uk_payment_idempotency_key";

    @ExceptionHandler(BillingAccountNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleBillingAccountNotFound(
            BillingAccountNotFoundException ex, WebRequest request) {
        Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", ex.getMessage());
        errorMap.put("status", "NOT_FOUND");
        return new ResponseEntity<>(errorMap, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(BillingAccountAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleBillingAccountAlreadyExists(
            BillingAccountAlreadyExistsException ex, WebRequest request) {
        Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", ex.getMessage());
        errorMap.put("status", "ALREADY_EXISTS");
        return new ResponseEntity<>(errorMap, HttpStatus.CONFLICT);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGlobalException(
            Exception ex, WebRequest request) {

        log.error("Unexpected internal server error", ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "An unexpected error occurred",
                        "status", "ERROR"
                ));
    }

    @ExceptionHandler(InvoiceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleInvoiceNotFound(
            InvoiceNotFoundException ex) {

        Map<String, String> errorMap = new HashMap<>();

        errorMap.put("error", ex.getMessage());
        errorMap.put("status", "NOT_FOUND");

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(errorMap);
    }

    @ExceptionHandler(InvoiceAlreadyExistsException.class)
    public ResponseEntity<Map<String, String>> handleInvoiceAlreadyExists(
            InvoiceAlreadyExistsException ex) {

        Map<String, String> errorMap = new HashMap<>();

        errorMap.put("error", ex.getMessage());
        errorMap.put("status", "ALREADY_EXISTS");

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorMap);
    }

    @ExceptionHandler(InvalidInvoiceStateException.class)
    public ResponseEntity<Map<String, String>> handleInvalidInvoiceState(
            InvalidInvoiceStateException ex) {

        Map<String, String> errorMap = new HashMap<>();

        errorMap.put("error", ex.getMessage());
        errorMap.put("status", "INVALID_INVOICE_STATE");

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(errorMap);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        return ResponseEntity.badRequest().body(errors);
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    public ResponseEntity<Map<String, String>> handlePaymentNotFound(
            PaymentNotFoundException ex) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                        "error", ex.getMessage(),
                        "status", "PAYMENT_NOT_FOUND"
                ));
    }

    @ExceptionHandler(InvalidPaymentAmountException.class)
    public ResponseEntity<Map<String, String>> handleInvalidPaymentAmount(
            InvalidPaymentAmountException ex) {

        return ResponseEntity.badRequest()
                .body(Map.of(
                        "error", ex.getMessage(),
                        "status", "INVALID_PAYMENT_AMOUNT"
                ));
    }

    @ExceptionHandler(IdempotencyConflictException.class)
    public ResponseEntity<Map<String, String>> handleIdempotencyConflict(
            IdempotencyConflictException ex) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of(
                        "error", ex.getMessage(),
                        "status", "IDEMPOTENCY_CONFLICT"
                ));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>>
    handleDataIntegrityViolation(DataIntegrityViolationException ex) {

        Throwable cause = ex.getCause();

        if (cause instanceof ConstraintViolationException violation
                && IDEMPOTENCY_CONSTRAINT.equals(
                violation.getConstraintName())) {

            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "error", "Idempotency key already used",
                            "status", "IDEMPOTENCY_CONFLICT"
                    ));
        }

        log.error("Unexpected database integrity violation", ex);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "An unexpected database error occurred",
                        "status", "ERROR"
                ));
    }

    @ExceptionHandler(InvalidPaginationException.class)
    public ResponseEntity<Map<String, String>>
    handleInvalidPagination(InvalidPaginationException ex) {

        return ResponseEntity.badRequest()
                .body(Map.of(
                        "error", ex.getMessage(),
                        "status", "INVALID_PAGINATION"
                ));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>>
    handleTypeMismatch(MethodArgumentTypeMismatchException ex) {

        return ResponseEntity.badRequest()
                .body(Map.of(
                        "error", "Invalid value for parameter: "
                                + ex.getName(),
                        "status", "INVALID_PARAMETER"
                ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>>
    handleHttpMessageNotReadable(HttpMessageNotReadableException ex) {

        return ResponseEntity.badRequest()
                .body(Map.of(
                        "error", "Malformed JSON or invalid request body",
                        "status", "INVALID_REQUEST_BODY"
                ));
    }
}
