package com.example.template.shared.api;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * A stable machine-readable {@code code} (translated by the frontend) plus an English {@code message}
 * for developers, logs and as a fallback.
 */
public record ApiError(
        @NotNull String code,
        @NotNull String message,
        @NotNull List<FieldViolation> details) {

    public static ApiError of(ErrorCode errorCode) {
        return new ApiError(errorCode.name(), errorCode.message(), List.of());
    }

    public static ApiError of(ErrorCode errorCode, String message) {
        return new ApiError(errorCode.name(), message, List.of());
    }

    public static ApiError of(ErrorCode errorCode, List<FieldViolation> details) {
        return new ApiError(errorCode.name(), errorCode.message(), details);
    }
}
