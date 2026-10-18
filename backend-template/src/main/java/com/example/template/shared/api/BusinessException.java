package com.example.template.shared.api;

import lombok.Getter;

/**
 * Thrown by services for expected failures. {@link GlobalExceptionHandler} turns it into an {@link ApiResponse}.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
