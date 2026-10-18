package com.example.template.shared.storage;

import java.io.IOException;
import java.io.InputStream;

/**
 * An open stored file. Close it (try-with-resources) once read.
 */
public record StoredFile(InputStream content, String contentType, long size) implements AutoCloseable {

    @Override
    public void close() throws IOException {
        content.close();
    }
}
