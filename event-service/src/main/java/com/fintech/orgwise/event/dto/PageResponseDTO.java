package com.fintech.orgwise.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.data.domain.Page;

/** Stable page representation used by the frontend. */
@Schema(description = "Stable paginated result envelope")
public record PageResponseDTO<T>(
        @Schema(description = "Items on this page") List<T> content,
        @Schema(description = "Zero-based page number", example = "0") int page,
        @Schema(description = "Requested page size", example = "10") int size,
        @Schema(description = "Total number of matching items", example = "57") long totalElements,
        @Schema(description = "Total number of pages", example = "6") int totalPages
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
