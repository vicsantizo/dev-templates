package com.example.template.shared.storage;

import java.io.InputStream;

/**
 * File storage, independent of where the bytes live. Features depend on this interface only; the implementation is
 * picked with {@code app.storage.type} ({@code minio} or {@code filesystem}).
 *
 * <p>Keys are paths like {@code <feature>/<entity id>/<uuid>}. Features keep the key and the file metadata in the
 * owning record (a MongoDB document when the project has a database).
 *
 * <p>To add a backend (Azure Blob, Google Cloud Storage, ...): implement this interface, register it in a
 * {@code @Configuration} with {@code @ConditionalOnProperty(name = "app.storage.type", havingValue = "<name>")}, and add
 * the name to {@link StorageProperties.Type}. AWS S3 and other S3-compatible stores already work with the
 * {@code minio} implementation: point its endpoint at them.
 */
public interface StorageService {

    /** Stores {@code content} under {@code key}, replacing any existing file with the same key. */
    void upload(String key, InputStream content, long size, String contentType);

    /**
     * Opens a stored file. The caller closes it.
     *
     * @throws com.example.template.shared.api.BusinessException with {@link StorageErrorCode#STORAGE_FILE_NOT_FOUND}
     */
    StoredFile download(String key);

    /** A short-lived URL a browser can download the file from, without credentials. */
    DownloadLink downloadUrl(String key);

    /** Removes the file. Does nothing when it does not exist. */
    void delete(String key);
}
