package com.example.template.shared.api;

import jakarta.validation.constraints.NotNull;

/**
 * One invalid field: its name, the constraint that failed (e.g. {@code NotBlank}) and a default message.
 */
public record FieldViolation(
        @NotNull String field, String code, @NotNull String message) {}
