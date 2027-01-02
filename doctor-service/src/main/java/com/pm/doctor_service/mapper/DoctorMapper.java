package com.pm.doctor_service.mapper;

import com.pm.doctor_service.dto.DoctorRequestDTO;
import com.pm.doctor_service.dto.DoctorResponseDTO;
import com.pm.doctor_service.dto.DoctorUpdateRequestDTO;
import com.pm.doctor_service.model.Doctor;

import java.util.Locale;

public class DoctorMapper {

    private DoctorMapper() {
    }

    public static Doctor toEntity(DoctorRequestDTO request) {

        Doctor doctor = new Doctor();

        doctor.setName(request.name().trim());
        doctor.setEmail(normalizeEmail(request.email()));
        doctor.setPhone(request.phone().trim());
        doctor.setRegistrationNumber(
                normalizeRegistrationNumber(request.registrationNumber())
        );
        doctor.setSpecialization(request.specialization());
        doctor.setExperienceYears(request.experienceYears());
        doctor.setConsultationFee(request.consultationFee());

        return doctor;
    }

    public static DoctorResponseDTO toDTO(Doctor doctor) {

        return new DoctorResponseDTO(
                doctor.getId(),
                doctor.getName(),
                doctor.getEmail(),
                doctor.getPhone(),
                doctor.getRegistrationNumber(),
                doctor.getSpecialization(),
                doctor.getExperienceYears(),
                doctor.getConsultationFee(),
                doctor.getStatus(),
                doctor.getCreatedAt(),
                doctor.getUpdatedAt(),
                doctor.getVersion()
        );
    }

    public static void updateEntity(
            Doctor doctor,
            DoctorUpdateRequestDTO request) {

        doctor.setName(request.name().trim());
        doctor.setEmail(normalizeEmail(request.email()));
        doctor.setPhone(request.phone().trim());
        doctor.setRegistrationNumber(
                normalizeRegistrationNumber(request.registrationNumber())
        );
        doctor.setSpecialization(request.specialization());
        doctor.setExperienceYears(request.experienceYears());
        doctor.setConsultationFee(request.consultationFee());
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeRegistrationNumber(
            String registrationNumber) {

        return registrationNumber.trim().toUpperCase(Locale.ROOT);
    }
}