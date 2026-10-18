package com.example.template.shared.storage.minio;

import com.example.template.shared.storage.StorageException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;

/**
 * Creates the bucket at startup when {@code app.storage.minio.create-bucket=true} (local and test environments).
 * Retries while MinIO is still starting.
 */
@Slf4j
@RequiredArgsConstructor
class MinioBucketInitializer implements ApplicationRunner {

    private static final int ATTEMPTS = 10;

    private final MinioStorageService storage;

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        for (int attempt = 1; ; attempt++) {
            try {
                if (!storage.bucketExists()) {
                    storage.createBucket();
                    log.info("Created bucket {}", storage.bucket());
                }
                return;
            } catch (StorageException e) {
                if (attempt == ATTEMPTS) {
                    throw e;
                }
                log.info("MinIO not ready yet ({}/{}), retrying", attempt, ATTEMPTS);
                Thread.sleep(1000L * attempt);
            }
        }
    }
}
