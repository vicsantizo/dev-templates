package com.example.template.shared.storage;

import com.example.template.shared.api.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.http.HttpStatus;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum StorageErrorCode implements ErrorCode {
    STORAGE_FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "The file does not exist."),
    STORAGE_LINK_INVALID(HttpStatus.FORBIDDEN, "The download link is not valid."),
    STORAGE_LINK_EXPIRED(HttpStatus.GONE, "The download link has expired.");

    private final HttpStatus status;
    private final String message;
}
