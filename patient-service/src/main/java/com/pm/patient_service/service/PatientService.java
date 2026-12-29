package com.pm.patient_service.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import com.pm.patient_service.client.BillingInterface;
import com.pm.patient_service.dto.BillingRequestDTO;
import com.pm.patient_service.dto.PagedPatientResponseDTO;
import com.pm.patient_service.dto.PatientRequestDTO;
import com.pm.patient_service.dto.PatientResponseDTO;
import com.pm.patient_service.exception.EmailAlreadyExistsException;
import com.pm.patient_service.exception.PatientNotFoundException;
import com.pm.patient_service.kafka.KafkaProducer;
import com.pm.patient_service.mapper.PatientMapper;
import com.pm.patient_service.model.Patient;
import com.pm.patient_service.repository.PatientRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import com.pm.patient_service.enums.PatientStatus;
import com.pm.patient_service.exception.InactivePatientException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class PatientService {

    private static final Logger log =
            LoggerFactory.getLogger(PatientService.class);

    private static final String CACHE_PREFIX = "patient:v3:";

    @Value("${patient.cache.ttl-minutes:10}")
    private long cacheTtlMinutes;

    private final PatientRepository patientRepository;
    private final BillingInterface billingInterface;
    private final KafkaProducer kafkaProducer;
    private final RedisTemplate<String, PatientResponseDTO> redisTemplate;
    private final OutboxService outboxService;

    public PatientService(PatientRepository patientRepository, BillingInterface billingInterface,
                          KafkaProducer kafkaProducer, RedisTemplate<String, PatientResponseDTO> redisTemplate, OutboxService outboxService) {
        this.patientRepository = patientRepository;
        this.billingInterface = billingInterface;
        this.kafkaProducer = kafkaProducer;
        this.redisTemplate = redisTemplate;
        this.outboxService = outboxService;
    }


    public PatientResponseDTO getPatient(UUID id) {

        String cacheKey = CACHE_PREFIX + id;

        // Step 1: Check Redis
        try {

            PatientResponseDTO cachedPatient =
                    redisTemplate.opsForValue().get(cacheKey);

            if (cachedPatient != null) {

                log.debug("Patient cache HIT");

                return cachedPatient;
            }

            log.debug("Patient cache MISS");

        } catch (DataAccessException ex) {

            log.warn(
                    "Redis read failed. Falling back to PostgreSQL"
            );
        }

        // Step 2: Fetch from PostgreSQL
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() ->
                        new PatientNotFoundException(
                                "Patient not found with id: " + id
                        )
                );

        PatientResponseDTO response =
                PatientMapper.toDTO(patient);

        // Step 3: Store in Redis with TTL
        try {

            redisTemplate.opsForValue().set(
                    cacheKey,
                    response,
                    Duration.ofMinutes(cacheTtlMinutes)
            );

        } catch (DataAccessException ex) {

            log.warn("Redis cache write failed");
        }

        // Step 4: Return response
        return response;
    }

    public PagedPatientResponseDTO getPatients(int size, int page, String sort, String sortField, String searchValue) {

        Pageable pageable = PageRequest.of(page - 1, size,
                sort.equalsIgnoreCase("desc") ? Sort.by(sortField).descending() : Sort.by(sortField).ascending());

        Page<Patient> patientPage;
        if (searchValue != null && !searchValue.isEmpty()) {
            patientPage = patientRepository.findByNameContainingIgnoreCase(searchValue, pageable);
        } else {
            patientPage = patientRepository.findAll(pageable);
        }

        List<PatientResponseDTO> patientResponseDTOs = patientPage.getContent()
                .stream()
                .map(patient -> PatientMapper.toDTO(patient))
                .toList();

        PagedPatientResponseDTO pagedPatientResponseDTO = new PagedPatientResponseDTO();
        pagedPatientResponseDTO.setPatients(patientResponseDTOs);
        pagedPatientResponseDTO.setPage(patientPage.getNumber() + 1);
        pagedPatientResponseDTO.setSize(patientPage.getSize());
        pagedPatientResponseDTO.setTotalElements((int) patientPage.getTotalElements());
        pagedPatientResponseDTO.setTotalPages(patientPage.getTotalPages());

        return pagedPatientResponseDTO;
    }

    public PatientResponseDTO createPatient(PatientRequestDTO patientRequestDTO) {
        if (patientRepository.existsByEmail(patientRequestDTO.getEmail())) {
            throw new EmailAlreadyExistsException("Email already exists: " + patientRequestDTO.getEmail());
        }
        Patient patient = PatientMapper.toPatient(patientRequestDTO);
        Patient savedPatient = patientRepository.save(patient);
        // Use self-invocation to ensure Spring AOP intercepts the circuit breaker
        // self.callBillingService(savedPatient);
        kafkaProducer.sendPatientCreatedEvent(savedPatient);
        return PatientMapper.toDTO(savedPatient);
    }

    @CircuitBreaker(name = "billingService", fallbackMethod = "callBillingServiceFallback")
    @Retry(name = "billingRetry")
    public void callBillingService(Patient savedPatient) {
        BillingRequestDTO billingRequest = new BillingRequestDTO();
        // Use Feign client to create billing account for the new patient
        billingRequest.setName(savedPatient.getName());
        billingRequest.setEmail(savedPatient.getEmail());
        billingRequest.setPatientId(savedPatient.getId().toString());
        billingRequest.setAccountType("STANDARD");
        billingInterface.createBillingAccount(billingRequest);
    }

    public void callBillingServiceFallback(Patient savedPatient, Throwable e) {
        // Log error but don't fail patient creation if billing service fails or circuit
        // is open
        System.err
                .println("Failed to create billing account for patient (Circuit Breaker Fallback): " + e.getMessage());
        kafkaProducer.sendBillingAccountEvent(savedPatient);
    }

    @Transactional
    public PatientResponseDTO updatePatient(UUID id, PatientRequestDTO patientRequestDTO) {
        Patient patient = getPatientForUpdate(id);

        if (patient.getStatus() == PatientStatus.INACTIVE) {

            throw new InactivePatientException(
                    "Cannot update an inactive patient"
            );
        }
        if (patientRepository.existsByEmailAndIdNot(patientRequestDTO.getEmail(), id)) {
            throw new EmailAlreadyExistsException("Email already exists: " + patientRequestDTO.getEmail());
        }
        patient.setName(patientRequestDTO.getName());
        patient.setEmail(patientRequestDTO.getEmail());
        patient.setAddress(patientRequestDTO.getAddress());
        patient.setDateOfBirth(patientRequestDTO.getDateOfBirth());
        Patient updatedPatient = patientRepository.save(patient);
        evictCacheAfterCommit(id);
        kafkaProducer.sendPatientUpdatedEvent(updatedPatient);
        return PatientMapper.toDTO(updatedPatient);
    }

    @Transactional
    public PatientResponseDTO deactivatePatient(UUID id) {

        Patient patient = getPatientForUpdate(id);

        if (patient.getStatus() == PatientStatus.INACTIVE) {
            return PatientMapper.toDTO(patient);
        }

        patient.setStatus(PatientStatus.INACTIVE);

        patient.setStatusVersion(
                patient.getStatusVersion() + 1
        );

        outboxService.savePatientStatusChangedEvent(patient);

        evictCacheAfterCommit(id);

        return PatientMapper.toDTO(patient);
    }

    @Transactional
    public PatientResponseDTO activatePatient(UUID id) {

        Patient patient = getPatientForUpdate(id);

        if (patient.getStatus() == PatientStatus.ACTIVE) {
            return PatientMapper.toDTO(patient);
        }

        patient.setStatus(PatientStatus.ACTIVE);

        patient.setStatusVersion(
                patient.getStatusVersion() + 1
        );

        outboxService.savePatientStatusChangedEvent(patient);

        evictCacheAfterCommit(id);

        return PatientMapper.toDTO(patient);
    }

    private void evictPatientCache(UUID id) {

        String cacheKey = CACHE_PREFIX + id;

        try {

            redisTemplate.delete(cacheKey);

            log.debug("Patient cache evicted");

        } catch (DataAccessException ex) {

            log.warn("Failed to evict patient cache");
        }
    }

    private Patient getPatientForUpdate(UUID id) {

        return patientRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new PatientNotFoundException(
                                "Patient not found with id: " + id
                        )
                );
    }

    private void evictCacheAfterCommit(UUID id) {

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {
                        evictPatientCache(id);
                    }
                }
        );
    }
}
