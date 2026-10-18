package com.example.template.shared.api;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * The envelope every endpoint returns. Exactly one of {@code data} and {@code error} is set.
 */
public record ApiResponse<T>(
        @NotNull boolean success,
        T data,
        ApiError error,
        @NotNull Instant timestamp) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, Instant.now());
    }

    public static <T> ApiResponse<T> fail(ApiError error) {
        return new ApiResponse<>(false, null, error, Instant.now());
    }
}
