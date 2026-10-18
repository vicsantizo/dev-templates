package com.example.template.features.example.error;

import com.example.template.shared.api.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

/**
 * Every code here needs a key in the frontend's errors/en.json and errors/es.json.
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum ExampleErrorCode implements ErrorCode {
    EXAMPLE_NOT_FOUND(HttpStatus.NOT_FOUND, "The example does not exist."),
    EXAMPLE_ATTACHMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "The example has no attachment."),
    EXAMPLE_ATTACHMENT_EMPTY(HttpStatus.BAD_REQUEST, "The uploaded file is empty.");

    private final HttpStatus status;
    private final String message;
}
