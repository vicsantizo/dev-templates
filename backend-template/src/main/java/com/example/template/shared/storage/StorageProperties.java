package com.example.template.shared.storage;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Storage settings under {@code app.storage}. Only the section matching {@code type} is used.
 *
 * @param downloadUrlExpiry how long a {@link StorageService#downloadUrl} link stays valid
 */
@ConfigurationProperties("app.storage")
public record StorageProperties(
        @DefaultValue("minio") Type type,
        @DefaultValue("15m") Duration downloadUrlExpiry,
        @DefaultValue Minio minio,
        @DefaultValue Filesystem filesystem) {

    public enum Type {
        MINIO,
        FILESYSTEM
    }

    /**
     * MinIO or any S3-compatible store (AWS S3 included).
     *
     * @param publicEndpoint endpoint browsers use for download links, when it differs from {@code endpoint}
     *                       (inside compose the backend reaches http://minio:9000, the browser http://localhost:9000)
     * @param createBucket   create the bucket at startup when it is missing; meant for local and test environments
     */
    public record Minio(
            String endpoint,
            String publicEndpoint,
            String accessKey,
            String secretKey,
            String bucket,
            @DefaultValue("us-east-1") String region,
            @DefaultValue("false") boolean createBucket) {

        public String presignEndpoint() {
            return publicEndpoint == null || publicEndpoint.isBlank() ? endpoint : publicEndpoint;
        }
    }

    /**
     * Files on the local disk, for development without Docker or single-node setups.
     *
     * @param root          folder the files are written to
     * @param publicBaseUrl base URL of this backend as browsers see it; download links point at it
     * @param signingSecret HMAC key for download links, at least 32 characters
     */
    public record Filesystem(
            @DefaultValue("./data/files") Path root,
            @DefaultValue("http://localhost:8080") String publicBaseUrl,
            String signingSecret) {}
}
