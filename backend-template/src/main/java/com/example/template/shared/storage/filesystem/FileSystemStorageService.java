package com.example.template.shared.storage.filesystem;

import com.example.template.shared.api.BusinessException;
import com.example.template.shared.storage.DownloadLink;
import com.example.template.shared.storage.StorageErrorCode;
import com.example.template.shared.storage.StorageException;
import com.example.template.shared.storage.StorageProperties;
import com.example.template.shared.storage.StorageService;
import com.example.template.shared.storage.StoredFile;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;

/**
 * {@link StorageService} on the local disk. Each file sits at {@code <root>/<key>}, its content type in a
 * {@code <key>.meta} file next to it. Download links point at {@link FileDownloadController} and are signed.
 */
class FileSystemStorageService implements StorageService {

    static final String DOWNLOAD_PATH = "/api/storage/files";
    private static final String META_SUFFIX = ".meta";

    private final Path root;
    private final String publicBaseUrl;
    private final Duration linkExpiry;
    private final DownloadLinkSigner signer;

    FileSystemStorageService(StorageProperties properties, DownloadLinkSigner signer) {
        this.root = properties.filesystem().root().toAbsolutePath().normalize();
        this.publicBaseUrl = properties.filesystem().publicBaseUrl().replaceAll("/+$", "");
        this.linkExpiry = properties.downloadUrlExpiry();
        this.signer = signer;
    }

    @Override
    public void upload(String key, InputStream content, long size, String contentType) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Path temp = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
            try {
                Files.copy(content, temp, StandardCopyOption.REPLACE_EXISTING);
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temp);
            }
            Files.writeString(meta(target), contentType == null ? "" : contentType);
        } catch (IOException e) {
            throw new StorageException("Upload failed for " + key, e);
        }
    }

    @Override
    public StoredFile download(String key) {
        Path file = resolve(key);
        try {
            InputStream content = Files.newInputStream(file);
            String contentType = Files.exists(meta(file)) ? Files.readString(meta(file)) : "";
            return new StoredFile(content, contentType.isBlank() ? null : contentType, Files.size(file));
        } catch (NoSuchFileException e) {
            throw new BusinessException(StorageErrorCode.STORAGE_FILE_NOT_FOUND);
        } catch (IOException e) {
            throw new StorageException("Download failed for " + key, e);
        }
    }

    @Override
    public DownloadLink downloadUrl(String key) {
        resolve(key);
        Instant expiresAt = Instant.now().plus(linkExpiry);
        long expires = expiresAt.getEpochSecond();
        String url = publicBaseUrl + DOWNLOAD_PATH
                + "?key=" + URLEncoder.encode(key, StandardCharsets.UTF_8)
                + "&expires=" + expires
                + "&signature=" + signer.sign(key, expires);
        return new DownloadLink(url, Instant.ofEpochSecond(expires));
    }

    @Override
    public void delete(String key) {
        Path file = resolve(key);
        try {
            Files.deleteIfExists(file);
            Files.deleteIfExists(meta(file));
        } catch (IOException e) {
            throw new StorageException("Delete failed for " + key, e);
        }
    }

    /** Maps a key to a path inside {@code root}; keys that would escape it (e.g. {@code ../}) are rejected. */
    private Path resolve(String key) {
        if (key == null || key.isBlank() || key.endsWith(META_SUFFIX)) {
            throw new IllegalArgumentException("Invalid storage key: " + key);
        }
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root) || path.equals(root)) {
            throw new IllegalArgumentException("Storage key escapes the storage root: " + key);
        }
        return path;
    }

    private static Path meta(Path file) {
        return file.resolveSibling(file.getFileName() + META_SUFFIX);
    }
}
