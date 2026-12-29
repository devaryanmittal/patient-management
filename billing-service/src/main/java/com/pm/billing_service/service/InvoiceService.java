package com.pm.billing_service.service;

import com.pm.billing_service.dto.InvoiceRequestDTO;
import com.pm.billing_service.dto.InvoiceResponseDTO;
import com.pm.billing_service.enums.BillingAccountStatus;
import com.pm.billing_service.enums.InvoiceStatus;
import com.pm.billing_service.exception.BillingAccountNotFoundException;
import com.pm.billing_service.exception.InvoiceAlreadyExistsException;
import com.pm.billing_service.exception.InvoiceNotFoundException;
import com.pm.billing_service.exception.InvalidInvoiceStateException;
import com.pm.billing_service.mapper.InvoiceMapper;
import com.pm.billing_service.model.BillingAccount;
import com.pm.billing_service.model.Invoice;
import com.pm.billing_service.repository.BillingAccountRepository;
import com.pm.billing_service.repository.InvoiceRepository;

import com.pm.billing_service.enums.PatientStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.pm.billing_service.dto.PagedResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Year;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;

    private final BillingAccountRepository billingAccountRepository;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            BillingAccountRepository billingAccountRepository) {

        this.invoiceRepository = invoiceRepository;
        this.billingAccountRepository = billingAccountRepository;
    }

    // Generate invoice number
    private String generateInvoiceNumber() {

        Long sequence = invoiceRepository.getNextInvoiceNumber();

        return String.format(
                "INV-%d-%06d",
                Year.now().getValue(),
                sequence
        );
    }

    // Create invoice
    @Transactional
    public InvoiceResponseDTO createInvoice(
            InvoiceRequestDTO request) {

        BillingAccount billingAccount = billingAccountRepository
                .findByIdForUpdate(request.getBillingAccountId())
                .orElseThrow(() ->
                        new BillingAccountNotFoundException(
                                "Billing account not found: "
                                        + request.getBillingAccountId()
                        )
                );

        if (billingAccount.getStatus() != BillingAccountStatus.ACTIVE) {

            throw new InvalidInvoiceStateException(
                    "Cannot create invoice for an inactive billing account"
            );
        }

        if (billingAccount.getPatientStatus() != PatientStatus.ACTIVE) {

            throw new InvalidInvoiceStateException(
                    "Cannot create invoice for an inactive patient"
            );
        }

        if (request.getAppointmentId() != null &&
                invoiceRepository.existsByAppointmentId(
                        request.getAppointmentId())) {

            throw new InvoiceAlreadyExistsException(
                    "Invoice already exists for appointment: "
                            + request.getAppointmentId()
            );
        }

        String invoiceNumber = generateInvoiceNumber();

        Invoice invoice = InvoiceMapper.toEntity(
                request,
                billingAccount,
                invoiceNumber
        );

        Invoice savedInvoice = invoiceRepository.saveAndFlush(invoice);

        return InvoiceMapper.toDTO(savedInvoice);
    }

    // Get invoice by ID
    @Transactional(readOnly = true)
    public InvoiceResponseDTO getInvoiceById(UUID id) {

        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() ->
                        new InvoiceNotFoundException(
                                "Invoice not found: " + id
                        )
                );

        return InvoiceMapper.toDTO(invoice);
    }

    // Get invoice by invoice number
    @Transactional(readOnly = true)
    public InvoiceResponseDTO getInvoiceByNumber(
            String invoiceNumber) {

        Invoice invoice = invoiceRepository
                .findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() ->
                        new InvoiceNotFoundException(
                                "Invoice not found: " + invoiceNumber
                        )
                );

        return InvoiceMapper.toDTO(invoice);
    }

    // Get all invoices belonging to a patient
    @Transactional(readOnly = true)
    public PagedResponseDTO<InvoiceResponseDTO>
    getInvoicesByPatientId(UUID patientId, Pageable pageable) {

        Page<InvoiceResponseDTO> invoices = invoiceRepository
                .findByBillingAccount_PatientId(patientId, pageable)
                .map(InvoiceMapper::toDTO);

        return new PagedResponseDTO<>(invoices);
    }

    // Get invoices by status
    @Transactional(readOnly = true)
    public PagedResponseDTO<InvoiceResponseDTO>
    getInvoicesByStatus(InvoiceStatus status, Pageable pageable) {

        Page<InvoiceResponseDTO> invoices = invoiceRepository
                .findByStatus(status, pageable)
                .map(InvoiceMapper::toDTO);

        return new PagedResponseDTO<>(invoices);
    }

    // Cancel invoice
    @Transactional
    public InvoiceResponseDTO cancelInvoice(UUID id) {

        Invoice invoice = invoiceRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new InvoiceNotFoundException(
                                "Invoice not found: " + id
                        )
                );

        if (invoice.getStatus() != InvoiceStatus.PENDING) {

            throw new InvalidInvoiceStateException(
                    "Only pending invoices can be cancelled"
            );
        }

        invoice.setStatus(InvoiceStatus.CANCELLED);

        Invoice updatedInvoice =
                invoiceRepository.saveAndFlush(invoice);

        return InvoiceMapper.toDTO(updatedInvoice);
    }
}