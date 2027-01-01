package com.pm.billing_service.service;

import java.time.LocalDateTime;
import java.util.UUID;

import com.pm.billing_service.dto.UpdateBillingAccountRequestDTO;
import com.pm.billing_service.enums.BillingAccountStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.pm.billing_service.kafka.PatientStatusChangedEvent;
import com.pm.billing_service.dto.BillingRequestDTO;
import com.pm.billing_service.dto.BillingResponseDTO;
import com.pm.billing_service.exception.BillingAccountAlreadyExistsException;
import com.pm.billing_service.exception.BillingAccountNotFoundException;
import com.pm.billing_service.mapper.BillingMapper;
import com.pm.billing_service.model.BillingAccount;
import com.pm.billing_service.repository.BillingAccountRepository;
import org.springframework.transaction.annotation.Transactional;
import com.pm.billing_service.dto.PagedResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.pm.billing_service.kafka.KafkaEvent;
import com.pm.billing_service.enums.PatientStatus;

@Service
public class BillingService {

    private static final Logger log = LoggerFactory.getLogger(BillingService.class);

    private final BillingAccountRepository billingAccountRepository;

    public BillingService(BillingAccountRepository billingAccountRepository) {
        this.billingAccountRepository = billingAccountRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponseDTO<BillingResponseDTO>
    getAllBillingAccounts(Pageable pageable) {

        Page<BillingResponseDTO> billingAccounts =
                billingAccountRepository
                        .findAll(pageable)
                        .map(BillingMapper::toDTO);

        return new PagedResponseDTO<>(billingAccounts);
    }

    public BillingResponseDTO getBillingAccountByPatientId(UUID patientId) {
        BillingAccount billingAccount = billingAccountRepository.findByPatientId(patientId)
                .orElseThrow(() -> new BillingAccountNotFoundException(
                        "Billing account not found for patient: " + patientId));
        return BillingMapper.toDTO(billingAccount);
    }

    public BillingResponseDTO createBillingAccount(BillingRequestDTO billingRequestDTO) {
        if (billingAccountRepository.existsByPatientId(UUID.fromString(billingRequestDTO.getPatientId()))) {
            throw new BillingAccountAlreadyExistsException(
                    "Billing account already exists for patient: " + billingRequestDTO.getPatientId());
        }

        log.info("Creating billing account for patient: {}", billingRequestDTO.getPatientId());

        BillingAccount billingAccount = BillingMapper.toEntity(billingRequestDTO);
        billingAccount.setCreatedDate(LocalDateTime.now());
        billingAccount.setLastModifiedDate(LocalDateTime.now());

        BillingAccount savedAccount = billingAccountRepository.save(billingAccount);
        log.info("Billing account created successfully with ID: {}", savedAccount.getId());

        return BillingMapper.toDTO(savedAccount);
    }

    @Transactional
    public BillingResponseDTO updateBillingAccount(
            UUID id,
            UpdateBillingAccountRequestDTO requestDTO) {

        BillingAccount billingAccount = billingAccountRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                        new BillingAccountNotFoundException(
                                "Billing account not found with id: " + id
                        )
                );

        billingAccount.setAccountType(
                requestDTO.getAccountType().trim()
        );

        billingAccount.setLastModifiedDate(LocalDateTime.now());

        return BillingMapper.toDTO(billingAccount);
    }

    @Transactional
    public BillingResponseDTO deactivateBillingAccount(UUID id) {

        BillingAccount billingAccount = billingAccountRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new BillingAccountNotFoundException(
                                "Billing account not found with id: " + id
                        )
                );

        if (billingAccount.getStatus() == BillingAccountStatus.INACTIVE) {
            return BillingMapper.toDTO(billingAccount);
        }

        billingAccount.setStatus(BillingAccountStatus.INACTIVE);
        billingAccount.setLastModifiedDate(LocalDateTime.now());

        log.info("Billing account deactivated with ID: {}", id);

        return BillingMapper.toDTO(billingAccount);
    }

    @Transactional
    public BillingResponseDTO activateBillingAccount(UUID id) {

        BillingAccount billingAccount = billingAccountRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new BillingAccountNotFoundException(
                                "Billing account not found with id: " + id
                        )
                );

        if (billingAccount.getStatus() == BillingAccountStatus.ACTIVE) {
            return BillingMapper.toDTO(billingAccount);
        }

        billingAccount.setStatus(BillingAccountStatus.ACTIVE);
        billingAccount.setLastModifiedDate(LocalDateTime.now());

        log.info("Billing account activated with ID: {}", id);

        return BillingMapper.toDTO(billingAccount);
    }

    @Transactional
    public void processPatientStatusChangedEvent(
            PatientStatusChangedEvent event) {

        if (event == null
                || event.getEventId() == null
                || event.getPatientId() == null
                || event.getStatus() == null
                || event.getStatusVersion() == null
                || event.getStatusVersion() <= 0
                || event.getOccurredAt() == null) {

            throw new IllegalArgumentException(
                    "Invalid patient status event"
            );
        }

        BillingAccount billingAccount = billingAccountRepository
                .findByPatientIdForUpdate(event.getPatientId())
                .orElseThrow(() ->
                        new BillingAccountNotFoundException(
                                "Billing account not found for patient: "
                                        + event.getPatientId()
                        )
                );

        if (event.getStatusVersion()
                <= billingAccount.getLastProcessedPatientVersion()) {

            log.info("Duplicate or outdated event ignored: {}",
                    event.getEventId());

            return;
        }

        billingAccount.setPatientStatus(event.getStatus());

        billingAccount.setLastProcessedPatientVersion(
                event.getStatusVersion()
        );

        billingAccount.setLastModifiedDate(LocalDateTime.now());

        log.info("Processed patient status event: {}, version: {}",
                event.getEventId(),
                event.getStatusVersion());
    }

    @Transactional
    public void processPatientUpdatedEvent(KafkaEvent event) {

        if (event == null
                || event.getPatientId() == null
                || event.getStatus() == null
                || event.getPatientVersion() == null
                || event.getPatientVersion() <= 0
                || !"PATIENT_UPDATED".equals(event.getEventType())) {

            throw new IllegalArgumentException(
                    "Invalid patient updated event"
            );
        }

        UUID patientId = UUID.fromString(event.getPatientId());

        PatientStatus patientStatus =
                PatientStatus.valueOf(event.getStatus());

        BillingAccount billingAccount = billingAccountRepository
                .findByPatientIdForUpdate(patientId)
                .orElseThrow(() ->
                        new BillingAccountNotFoundException(
                                "Billing account not found for patient: "
                                        + patientId
                        )
                );

        if (event.getPatientVersion()
                <= billingAccount.getLastProcessedPatientVersion()) {

            log.info(
                    "Duplicate or outdated patient update ignored. "
                            + "Patient ID: {}, Version: {}",
                    patientId,
                    event.getPatientVersion()
            );

            return;
        }

        billingAccount.setName(event.getName());
        billingAccount.setEmail(event.getEmail());
        billingAccount.setPatientStatus(patientStatus);

        billingAccount.setLastProcessedPatientVersion(
                event.getPatientVersion()
        );

        billingAccount.setLastModifiedDate(LocalDateTime.now());

        log.info(
                "Processed patient update. Patient ID: {}, Version: {}",
                patientId,
                event.getPatientVersion()
        );
    }
}
