package com.example.template.shared.api;

import org.springframework.http.HttpStatus;

/**
 * Implemented by one enum per feature ({@code OrderErrorCode}, ...) and by {@link CommonErrorCode}.
 * Codes are UPPER_SNAKE_CASE, feature codes start with the feature name, and a released code never changes.
 */
public interface ErrorCode {

    /** The code itself, e.g. {@code ORDER_NOT_FOUND}. Enums provide it. */
    String name();

    HttpStatus status();

    /** Default English description. */
    String message();
}
