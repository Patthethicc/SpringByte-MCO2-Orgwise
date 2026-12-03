package com.fintech.orgwise.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/**
 * Stable JSON shape for paginated results. Spring's {@code PageImpl} JSON is not a stable API,
 * so every service returns this record instead.
 *
 * @param content       items on this page
 * @param page          zero-based page number
 * @param size          requested page size
 * @param totalElements total number of items
 * @param totalPages    total number of pages
 * @param <T>           item type
 */
@Schema(description = "Stable JSON shape for paginated results")
public record PageResponseDTO<T>(
        @Schema(description = "Items on this page") List<T> content,
        @Schema(description = "Zero-based page number", example = "0") int page,
        @Schema(description = "Requested page size", example = "20") int size,
        @Schema(description = "Total number of items", example = "57") long totalElements,
        @Schema(description = "Total number of pages", example = "3") int totalPages) {

    /**
     * Converts a Spring Data page, mapping each element.
     *
     * <p><b>Precondition:</b> page and mapper are non-null; mapper accepts every element of the
     * page.</p>
     * <p><b>Postcondition:</b> Returns a page with the same number, size and totals, and the
     * content mapped in order.</p>
     *
     * @param page   source page
     * @param mapper element mapper
     * @param <E>    source element type
     * @param <T>    target element type
     * @return the converted page
     */
    public static <E, T> PageResponseDTO<T> from(Page<E> page, Function<E, T> mapper) {
        return new PageResponseDTO<>(page.getContent().stream().map(mapper).toList(), page.getNumber(),
                page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
