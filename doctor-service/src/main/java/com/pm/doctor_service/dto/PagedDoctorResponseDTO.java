package com.pm.doctor_service.dto;

import java.util.List;

public record PagedDoctorResponseDTO(

        List<DoctorResponseDTO> doctors,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last

) {
}