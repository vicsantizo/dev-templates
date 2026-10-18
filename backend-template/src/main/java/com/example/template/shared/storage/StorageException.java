package com.example.template.shared.storage;

/**
 * An unexpected object-storage failure. Ends up as {@code INTERNAL_ERROR}.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
