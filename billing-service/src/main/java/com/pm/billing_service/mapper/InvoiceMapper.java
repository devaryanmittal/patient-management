package com.pm.billing_service.mapper;

import com.pm.billing_service.dto.InvoiceRequestDTO;
import com.pm.billing_service.dto.InvoiceResponseDTO;
import com.pm.billing_service.enums.InvoiceStatus;
import com.pm.billing_service.model.BillingAccount;
import com.pm.billing_service.model.Invoice;

public final class InvoiceMapper {

    private InvoiceMapper() {
    }

    public static Invoice toEntity(
            InvoiceRequestDTO request,
            BillingAccount billingAccount,
            String invoiceNumber) {

        Invoice invoice = new Invoice();

        invoice.setBillingAccount(billingAccount);
        invoice.setInvoiceNumber(invoiceNumber);
        invoice.setAppointmentId(request.getAppointmentId());
        invoice.setTotalAmount(request.getTotalAmount());
        invoice.setDueDate(request.getDueDate());
        invoice.setStatus(InvoiceStatus.PENDING);

        return invoice;
    }

    public static InvoiceResponseDTO toDTO(Invoice invoice) {

        return InvoiceResponseDTO.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .billingAccountId(invoice.getBillingAccount().getId())
                .patientId(invoice.getBillingAccount().getPatientId())
                .appointmentId(invoice.getAppointmentId())
                .totalAmount(invoice.getTotalAmount())
                .status(invoice.getStatus())
                .dueDate(invoice.getDueDate())
                .createdDate(invoice.getCreatedDate())
                .lastModifiedDate(invoice.getLastModifiedDate())
                .build();
    }
}