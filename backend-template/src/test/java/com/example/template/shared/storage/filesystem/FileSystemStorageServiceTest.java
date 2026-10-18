package com.example.template.shared.storage.filesystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.template.shared.api.BusinessException;
import com.example.template.shared.storage.StorageErrorCode;
import com.example.template.shared.storage.StorageProperties;
import com.example.template.shared.storage.StoredFile;
import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileSystemStorageServiceTest {

    private static final String SECRET = "test-only-signing-secret-0123456789abcdef";

    @TempDir
    Path root;

    FileSystemStorageService storage;

    @BeforeEach
    void setUp() {
        StorageProperties properties = new StorageProperties(
                StorageProperties.Type.FILESYSTEM,
                Duration.ofMinutes(5),
                new StorageProperties.Minio(null, null, null, null, null, "us-east-1", false),
                new StorageProperties.Filesystem(root, "http://localhost:8080/", SECRET));
        storage = new FileSystemStorageService(properties, new DownloadLinkSigner(SECRET));
    }

    @Test
    void uploadThenDownloadReturnsTheSameBytesAndType() throws Exception {
        storage.upload("example/1/a", new ByteArrayInputStream("abc".getBytes()), 3, "text/plain");

        try (StoredFile file = storage.download("example/1/a")) {
            assertThat(file.content().readAllBytes()).isEqualTo("abc".getBytes());
            assertThat(file.contentType()).isEqualTo("text/plain");
            assertThat(file.size()).isEqualTo(3);
        }
    }

    @Test
    void missingFileIsAFeatureError() {
        assertThatThrownBy(() -> storage.download("example/1/missing"))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(StorageErrorCode.STORAGE_FILE_NOT_FOUND));
    }

    @Test
    void keysCannotEscapeTheRoot() {
        assertThatThrownBy(() -> storage.upload("../outside", new ByteArrayInputStream(new byte[0]), 0, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.download("example/../../etc/passwd"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deleteIsQuietWhenTheFileIsMissing() {
        storage.delete("example/1/never-uploaded");
    }

    @Test
    void downloadLinkPointsAtTheBackendAndIsSigned() {
        var link = storage.downloadUrl("example/1/a");

        assertThat(link.url()).startsWith("http://localhost:8080/api/storage/files?key=example%2F1%2Fa&expires=");
        assertThat(link.url()).contains("&signature=");
        assertThat(link.expiresAt()).isAfter(java.time.Instant.now());
    }

    @Test
    void signerRejectsShortSecrets() {
        assertThatThrownBy(() -> new DownloadLinkSigner("too-short")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void signatureIsBoundToKeyAndExpiry() {
        DownloadLinkSigner signer = new DownloadLinkSigner(SECRET);
        String signature = signer.sign("example/1/a", 100);

        assertThat(signer.isValid("example/1/a", 100, signature)).isTrue();
        assertThat(signer.isValid("example/1/b", 100, signature)).isFalse();
        assertThat(signer.isValid("example/1/a", 101, signature)).isFalse();
    }
}
