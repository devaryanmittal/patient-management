package com.pm.patient_service.service;

import com.pm.patient_service.dto.PagedPatientResponseDTO;
import com.pm.patient_service.dto.PatientRequestDTO;
import com.pm.patient_service.dto.PatientResponseDTO;
import com.pm.patient_service.enums.PatientStatus;
import com.pm.patient_service.exception.EmailAlreadyExistsException;
import com.pm.patient_service.exception.InactivePatientException;
import com.pm.patient_service.exception.PatientNotFoundException;
import com.pm.patient_service.mapper.PatientMapper;
import com.pm.patient_service.model.Patient;
import com.pm.patient_service.repository.PatientRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class PatientService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "name",
            "email",
            "dateOfBirth",
            "registeredDate",
            "status"
    );

    private static final Logger log = LoggerFactory.getLogger(PatientService.class);

    private static final String CACHE_PREFIX = "patient:v3:";

    @Value("${patient.cache.ttl-minutes:10}")
    private long cacheTtlMinutes;

    private final PatientRepository patientRepository;
    private final RedisTemplate<String, PatientResponseDTO> redisTemplate;
    private final OutboxService outboxService;

    public PatientService(PatientRepository patientRepository, RedisTemplate<String, PatientResponseDTO> redisTemplate, OutboxService outboxService) {
        this.patientRepository = patientRepository;
        this.redisTemplate = redisTemplate;
        this.outboxService = outboxService;
    }


    public PatientResponseDTO getPatient(UUID id) {

        String cacheKey = CACHE_PREFIX + id;

        // Step 1: Check Redis
        try {

            PatientResponseDTO cachedPatient = redisTemplate.opsForValue().get(cacheKey);

            if (cachedPatient != null) {

                log.debug("Patient cache HIT");

                return cachedPatient;
            }

            log.debug("Patient cache MISS");

        } catch (DataAccessException ex) {

            log.warn("Redis read failed. Falling back to PostgreSQL");
        }

        // Step 2: Fetch from PostgreSQL
        Patient patient = patientRepository.findById(id).orElseThrow(() -> new PatientNotFoundException("Patient not found with id: " + id));

        PatientResponseDTO response = PatientMapper.toDTO(patient);

        // Step 3: Store in Redis with TTL
        try {

            redisTemplate.opsForValue().set(cacheKey, response, Duration.ofMinutes(cacheTtlMinutes));

        } catch (DataAccessException ex) {

            log.warn("Redis cache write failed");
        }

        // Step 4: Return response
        return response;
    }

    @Transactional(readOnly = true)
    public PagedPatientResponseDTO getPatients(
            int page,
            int size,
            String sort,
            String sortField,
            String searchValue) {

        validatePagination(page, size, sort, sortField);

        Sort.Direction direction =
                Sort.Direction.fromString(sort);

        Sort sorting = Sort.by(direction, sortField);

        if (!"id".equals(sortField)) {
            sorting = sorting.and(Sort.by("id"));
        }

        Pageable pageable = PageRequest.of(
                page - 1,
                size,
                sorting
        );

        Page<Patient> patientPage;

        if (searchValue != null && !searchValue.isBlank()) {

            patientPage = patientRepository
                    .findByNameContainingIgnoreCase(
                            searchValue.trim(),
                            pageable
                    );

        } else {
            patientPage = patientRepository.findAll(pageable);
        }

        List<PatientResponseDTO> patients = patientPage
                .getContent()
                .stream()
                .map(PatientMapper::toDTO)
                .toList();

        PagedPatientResponseDTO response =
                new PagedPatientResponseDTO();

        response.setPatients(patients);
        response.setPage(patientPage.getNumber() + 1);
        response.setSize(patientPage.getSize());
        response.setTotalElements(
                Math.toIntExact(patientPage.getTotalElements())
        );
        response.setTotalPages(patientPage.getTotalPages());

        return response;
    }

    @Transactional
    public PatientResponseDTO createPatient(PatientRequestDTO patientRequestDTO) {
        if (patientRepository.existsByEmail(patientRequestDTO.getEmail())) {
            throw new EmailAlreadyExistsException("Email already exists: " + patientRequestDTO.getEmail());
        }
        Patient patient = PatientMapper.toPatient(patientRequestDTO);
        Patient savedPatient = patientRepository.save(patient);
        // Use self-invocation to ensure Spring AOP intercepts the circuit breaker
        // self.callBillingService(savedPatient);
        outboxService.savePatientCreatedEvent(savedPatient);
        return PatientMapper.toDTO(savedPatient);
    }

    @Transactional
    public PatientResponseDTO updatePatient(UUID id, PatientRequestDTO patientRequestDTO) {
        Patient patient = getPatientForUpdate(id);

        if (patient.getStatus() == PatientStatus.INACTIVE) {

            throw new InactivePatientException("Cannot update an inactive patient");
        }
        if (patientRepository.existsByEmailAndIdNot(patientRequestDTO.getEmail(), id)) {
            throw new EmailAlreadyExistsException("Email already exists: " + patientRequestDTO.getEmail());
        }
        patient.setName(patientRequestDTO.getName());
        patient.setEmail(patientRequestDTO.getEmail());
        patient.setAddress(patientRequestDTO.getAddress());
        patient.setDateOfBirth(patientRequestDTO.getDateOfBirth());
        patient.setPatientVersion(patient.getPatientVersion() + 1);
        Patient updatedPatient = patientRepository.save(patient);
        evictCacheAfterCommit(id);
        outboxService.savePatientUpdatedEvent(updatedPatient);
        return PatientMapper.toDTO(updatedPatient);
    }

    @Transactional
    public PatientResponseDTO deactivatePatient(UUID id) {

        Patient patient = getPatientForUpdate(id);

        if (patient.getStatus() == PatientStatus.INACTIVE) {
            return PatientMapper.toDTO(patient);
        }

        patient.setStatus(PatientStatus.INACTIVE);

        patient.setPatientVersion(patient.getPatientVersion() + 1);

        outboxService.savePatientUpdatedEvent(patient);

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

        patient.setPatientVersion(patient.getPatientVersion() + 1);

        outboxService.savePatientUpdatedEvent(patient);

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

        return patientRepository.findByIdForUpdate(id).orElseThrow(() -> new PatientNotFoundException("Patient not found with id: " + id));
    }

    private void evictCacheAfterCommit(UUID id) {

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

            @Override
            public void afterCommit() {
                evictPatientCache(id);
            }
        });
    }

    private void validatePagination(
            int page,
            int size,
            String sort,
            String sortField) {

        if (page < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page number must be at least 1"
            );
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 100"
            );
        }

        if (!"asc".equalsIgnoreCase(sort)
                && !"desc".equalsIgnoreCase(sort)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sort direction must be asc or desc"
            );
        }

        if (!ALLOWED_SORT_FIELDS.contains(sortField)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort field"
            );
        }
    }
}
