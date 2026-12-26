package com.pm.billing_service.mapper;

import com.pm.billing_service.dto.PaymentRequestDTO;
import com.pm.billing_service.dto.PaymentResponseDTO;
import com.pm.billing_service.enums.PaymentStatus;
import com.pm.billing_service.model.Invoice;
import com.pm.billing_service.model.Payment;

public final class PaymentMapper {

    private PaymentMapper() {
    }

    public static Payment toEntity(
            PaymentRequestDTO request,
            Invoice invoice,
            String transactionReference) {

        Payment payment = new Payment();

        payment.setInvoice(invoice);
        payment.setAmount(request.getAmount());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setIdempotencyKey(request.getIdempotencyKey());
        payment.setTransactionReference(transactionReference);
        payment.setStatus(PaymentStatus.PENDING);

        return payment;
    }

    public static PaymentResponseDTO toDTO(Payment payment) {

        return PaymentResponseDTO.builder()
                .id(payment.getId())
                .invoiceId(payment.getInvoice().getId())
                .invoiceNumber(payment.getInvoice().getInvoiceNumber())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .transactionReference(payment.getTransactionReference())
                .idempotencyKey(payment.getIdempotencyKey())
                .paymentDate(payment.getPaymentDate())
                .createdDate(payment.getCreatedDate())
                .lastModifiedDate(payment.getLastModifiedDate())
                .build();
    }
}