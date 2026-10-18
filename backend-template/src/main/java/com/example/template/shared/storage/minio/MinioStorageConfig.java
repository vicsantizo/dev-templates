package com.example.template.shared.storage.minio;

import com.example.template.shared.storage.StorageProperties;
import io.minio.MinioClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

/**
 * Active when {@code app.storage.type=minio} (the default).
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.storage.type", havingValue = "minio", matchIfMissing = true)
public class MinioStorageConfig {

    @Bean
    MinioClient minioClient(StorageProperties properties) {
        StorageProperties.Minio minio = properties.minio();
        Assert.hasText(minio.endpoint(), "app.storage.minio.endpoint is required");
        Assert.hasText(minio.accessKey(), "app.storage.minio.access-key is required");
        Assert.hasText(minio.secretKey(), "app.storage.minio.secret-key is required");
        Assert.hasText(minio.bucket(), "app.storage.minio.bucket is required");
        return MinioClient.builder()
                .endpoint(minio.endpoint())
                .region(minio.region())
                .credentials(minio.accessKey(), minio.secretKey())
                .build();
    }

    @Bean
    MinioStorageService minioStorageService(MinioClient minioClient, StorageProperties properties) {
        return new MinioStorageService(minioClient, properties);
    }

    @Bean
    @ConditionalOnBooleanProperty("app.storage.minio.create-bucket")
    MinioBucketInitializer minioBucketInitializer(MinioStorageService storage) {
        return new MinioBucketInitializer(storage);
    }
}
