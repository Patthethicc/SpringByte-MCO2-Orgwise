package com.fintech.orgwise.event.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/** Stable page representation used by the frontend. */
public record PageResponseDTO<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static <T> PageResponseDTO<T> from(Page<T> p) {
        return new PageResponseDTO<>(
            p.getContent(),
            p.getNumber(),
            p.getSize(),
            p.getTotalElements(),
            p.getTotalPages()
        );
    }
}