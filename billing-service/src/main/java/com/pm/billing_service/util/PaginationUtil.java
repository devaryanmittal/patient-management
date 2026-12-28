package com.pm.billing_service.util;

import com.pm.billing_service.exception.InvalidPaginationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

public final class PaginationUtil {

    private static final int MAX_PAGE_SIZE = 100;

    private PaginationUtil() {
    }

    public static Pageable createPageable(
            int page,
            int size,
            String sortField,
            String direction,
            Set<String> allowedSortFields) {

        if (page < 0) {
            throw new InvalidPaginationException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidPaginationException(
                    "Page size must be between 1 and " + MAX_PAGE_SIZE
            );
        }

        if (!allowedSortFields.contains(sortField)) {
            throw new InvalidPaginationException(
                    "Invalid sort field. Allowed fields: "
                            + allowedSortFields
            );
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException ex) {
            throw new InvalidPaginationException(
                    "Sort direction must be ASC or DESC"
            );
        }

        Sort sort = Sort.by(sortDirection, sortField);

        if (!sortField.equals("id")) {
            sort = sort.and(Sort.by(sortDirection, "id"));
        }

        return PageRequest.of(page, size, sort);
    }
}