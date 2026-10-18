package com.example.template.shared.api;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * One page of a list endpoint. Returned as {@code ApiResponse<PageResponse<T>>}.
 */
public record PageResponse<T>(
        @NotNull List<T> items,
        @NotNull int page,
        @NotNull int size,
        @NotNull long totalItems,
        @NotNull int totalPages) {

    /** A page built by hand, e.g. from another service's results. {@code page} is zero-based. */
    public static <T> PageResponse<T> of(List<T> items, int page, int size, long totalItems) {
        int totalPages = size == 0 ? 0 : (int) Math.ceilDiv(totalItems, size);
        return new PageResponse<>(items, page, size, totalItems, totalPages);
    }
    // init:database:begin

    /** A page from a Spring Data query, with each entity mapped to its response DTO. */
    public static <E, T> PageResponse<T> from(
            org.springframework.data.domain.Page<E> page, java.util.function.Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
    // init:database:end
}
