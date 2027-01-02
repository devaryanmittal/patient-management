package com.pm.doctor_service.specification;

import com.pm.doctor_service.enums.DoctorStatus;
import com.pm.doctor_service.enums.Specialization;
import com.pm.doctor_service.model.Doctor;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DoctorSpecification {

    private DoctorSpecification() {
    }

    public static Specification<Doctor> filterDoctors(
            String name,
            Specialization specialization,
            Integer minExperience,
            BigDecimal minFee,
            BigDecimal maxFee,
            DoctorStatus status) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (name != null && !name.isBlank()) {

                predicates.add(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("name")),
                                "%" + name.trim().toLowerCase(Locale.ROOT) + "%"
                        )
                );
            }

            if (specialization != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("specialization"),
                                specialization
                        )
                );
            }

            if (minExperience != null) {

                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("experienceYears"),
                                minExperience
                        )
                );
            }

            if (minFee != null) {

                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("consultationFee"),
                                minFee
                        )
                );
            }

            if (maxFee != null) {

                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("consultationFee"),
                                maxFee
                        )
                );
            }

            if (status != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("status"),
                                status
                        )
                );
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}