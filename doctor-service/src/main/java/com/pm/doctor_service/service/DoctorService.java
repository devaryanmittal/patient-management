package com.pm.doctor_service.service;

import com.pm.doctor_service.dto.DoctorRequestDTO;
import com.pm.doctor_service.dto.DoctorResponseDTO;
import com.pm.doctor_service.exception.DoctorAlreadyExistsException;
import com.pm.doctor_service.exception.DoctorNotFoundException;
import com.pm.doctor_service.mapper.DoctorMapper;
import com.pm.doctor_service.model.Doctor;
import com.pm.doctor_service.repository.DoctorRepository;
import com.pm.doctor_service.dto.DoctorUpdateRequestDTO;
import com.pm.doctor_service.enums.DoctorStatus;
import com.pm.doctor_service.exception.DoctorVersionConflictException;
import com.pm.doctor_service.exception.InactiveDoctorException;
import com.pm.doctor_service.dto.DoctorStatusRequestDTO;
import com.pm.doctor_service.dto.PagedDoctorResponseDTO;
import com.pm.doctor_service.enums.Specialization;
import com.pm.doctor_service.specification.DoctorSpecification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "name",
            "specialization",
            "experienceYears",
            "consultationFee",
            "status",
            "createdAt"
    );

    private final DoctorRepository doctorRepository;
    private final DoctorCacheService doctorCacheService;


    @Transactional
    public DoctorResponseDTO registerDoctor(
            DoctorRequestDTO request) {

        String email = DoctorMapper.normalizeEmail(
                request.email()
        );

        String registrationNumber =
                DoctorMapper.normalizeRegistrationNumber(
                        request.registrationNumber()
                );

        if (doctorRepository.existsByEmailIgnoreCase(email)) {
            throw new DoctorAlreadyExistsException(
                    "Doctor with this email already exists"
            );
        }

        if (doctorRepository
                .existsByRegistrationNumberIgnoreCase(
                        registrationNumber)) {

            throw new DoctorAlreadyExistsException(
                    "Doctor with this registration number already exists"
            );
        }

        Doctor doctor = DoctorMapper.toEntity(request);

        Doctor savedDoctor =
                doctorRepository.saveAndFlush(doctor);

        return DoctorMapper.toDTO(savedDoctor);
    }

    public DoctorResponseDTO getDoctorById(UUID id) {

        return doctorCacheService.getDoctor(id)
                .orElseGet(() -> {

                    Doctor doctor = findDoctorById(id);

                    DoctorResponseDTO response =
                            DoctorMapper.toDTO(doctor);

                    doctorCacheService.cacheDoctor(response);

                    return response;
                });
    }

    private Doctor findDoctorById(UUID id) {

        return doctorRepository.findById(id)
                .orElseThrow(() ->
                        new DoctorNotFoundException(
                                "Doctor not found with ID: " + id
                        )
                );
    }

    @Transactional
    public DoctorResponseDTO updateDoctor(
            UUID id,
            DoctorUpdateRequestDTO request) {

        Doctor doctor = findDoctorById(id);

        validateVersion(doctor, request.version());

        if (doctor.getStatus() == DoctorStatus.INACTIVE) {
            throw new InactiveDoctorException(
                    "Cannot update an inactive doctor"
            );
        }

        String email = DoctorMapper.normalizeEmail(
                request.email()
        );

        String registrationNumber =
                DoctorMapper.normalizeRegistrationNumber(
                        request.registrationNumber()
                );

        if (doctorRepository.existsByEmailIgnoreCaseAndIdNot(
                email, id)) {

            throw new DoctorAlreadyExistsException(
                    "Doctor with this email already exists"
            );
        }

        if (doctorRepository
                .existsByRegistrationNumberIgnoreCaseAndIdNot(
                        registrationNumber, id)) {

            throw new DoctorAlreadyExistsException(
                    "Doctor with this registration number already exists"
            );
        }

        DoctorMapper.updateEntity(doctor, request);

        doctorRepository.flush();

        doctorCacheService.evictAfterCommit(id);

        return DoctorMapper.toDTO(doctor);
    }

    @Transactional
    public DoctorResponseDTO deactivateDoctor(
            UUID id,
            DoctorStatusRequestDTO request) {

        Doctor doctor = findDoctorById(id);

        if (doctor.getStatus() == DoctorStatus.INACTIVE) {
            return DoctorMapper.toDTO(doctor);
        }

        validateVersion(doctor, request.version());

        doctor.setStatus(DoctorStatus.INACTIVE);

        doctorRepository.flush();

        doctorCacheService.evictAfterCommit(id);

        return DoctorMapper.toDTO(doctor);
    }

    @Transactional
    public DoctorResponseDTO activateDoctor(
            UUID id,
            DoctorStatusRequestDTO request) {

        Doctor doctor = findDoctorById(id);

        if (doctor.getStatus() == DoctorStatus.ACTIVE) {
            return DoctorMapper.toDTO(doctor);
        }

        doctor.setStatus(DoctorStatus.ACTIVE);

        doctorRepository.flush();

        doctorCacheService.evictAfterCommit(id);

        return DoctorMapper.toDTO(doctor);
    }

    private void validateVersion(
            Doctor doctor,
            Long requestedVersion) {

        if (!doctor.getVersion().equals(requestedVersion)) {

            throw new DoctorVersionConflictException(
                    "Doctor profile has been modified. "
                            + "Please refresh and try again."
            );
        }
    }

    @Transactional(readOnly = true)
    public PagedDoctorResponseDTO getDoctors(
            String name,
            Specialization specialization,
            Integer minExperience,
            BigDecimal minFee,
            BigDecimal maxFee,
            DoctorStatus status,
            int page,
            int size,
            String sortField,
            String sort) {

        validateSearchParameters(
                minExperience,
                minFee,
                maxFee,
                page,
                size,
                sortField,
                sort
        );

        Sort.Direction direction = Sort.Direction.fromString(sort);

        Sort sorting = Sort.by(direction, sortField);

        if (!"id".equals(sortField)) {
            sorting = sorting.and(Sort.by("id"));
        }

        Pageable pageable = PageRequest.of(
                page - 1,
                size,
                sorting
        );

        Specification<Doctor> specification =
                DoctorSpecification.filterDoctors(
                        name,
                        specialization,
                        minExperience,
                        minFee,
                        maxFee,
                        status
                );

        Page<Doctor> doctorPage =
                doctorRepository.findAll(specification, pageable);

        List<DoctorResponseDTO> doctors = doctorPage
                .getContent()
                .stream()
                .map(DoctorMapper::toDTO)
                .toList();

        return new PagedDoctorResponseDTO(
                doctors,
                doctorPage.getNumber() + 1,
                doctorPage.getSize(),
                doctorPage.getTotalElements(),
                doctorPage.getTotalPages(),
                doctorPage.isLast()
        );
    }

    private void validateSearchParameters(
            Integer minExperience,
            BigDecimal minFee,
            BigDecimal maxFee,
            int page,
            int size,
            String sortField,
            String sort) {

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

        if (minExperience != null && minExperience < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum experience cannot be negative"
            );
        }

        if (minFee != null && minFee.signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum fee cannot be negative"
            );
        }

        if (maxFee != null && maxFee.signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Maximum fee cannot be negative"
            );
        }

        if (minFee != null && maxFee != null
                && minFee.compareTo(maxFee) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Minimum fee cannot exceed maximum fee"
            );
        }
    }
}