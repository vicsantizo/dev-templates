package com.example.template;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.MinIOContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Real MinIO for tests of the default storage backend, using the same pinned image as docker-compose.yml.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MinioTestcontainersConfiguration {

    static final String MINIO_IMAGE =
            "cgr.dev/chainguard/minio@sha256:709099319add48dfb44aa596a7070d3ddd8dd04d7ae881765719aec29df9e510";

    @Bean
    MinIOContainer minioContainer() {
        return new MinIOContainer(DockerImageName.parse(MINIO_IMAGE).asCompatibleSubstituteFor("minio/minio"));
    }

    @Bean
    DynamicPropertyRegistrar minioStorageProperties(MinIOContainer minio) {
        return registry -> {
            registry.add("app.storage.type", () -> "minio");
            registry.add("app.storage.minio.endpoint", minio::getS3URL);
            registry.add("app.storage.minio.access-key", minio::getUserName);
            registry.add("app.storage.minio.secret-key", minio::getPassword);
            registry.add("app.storage.minio.create-bucket", () -> "true");
        };
    }
}
