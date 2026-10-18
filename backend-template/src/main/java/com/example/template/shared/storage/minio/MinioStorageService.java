package com.example.template.shared.storage.minio;

import com.example.template.shared.api.BusinessException;
import com.example.template.shared.storage.DownloadLink;
import com.example.template.shared.storage.StorageErrorCode;
import com.example.template.shared.storage.StorageException;
import com.example.template.shared.storage.StorageProperties;
import com.example.template.shared.storage.StorageService;
import com.example.template.shared.storage.StoredFile;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.Http;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * {@link StorageService} on MinIO or any S3-compatible store. Download links are S3 presigned URLs.
 */
class MinioStorageService implements StorageService {

    private final MinioClient minio;
    /** Signs URLs for the endpoint browsers see. Signing is local: this client never calls the store. */
    private final MinioClient presigner;

    private final String bucket;
    private final Duration linkExpiry;

    MinioStorageService(MinioClient minio, StorageProperties properties) {
        StorageProperties.Minio settings = properties.minio();
        this.minio = minio;
        this.bucket = settings.bucket();
        this.linkExpiry = properties.downloadUrlExpiry();
        this.presigner = MinioClient.builder()
                .endpoint(settings.presignEndpoint())
                .region(settings.region())
                .credentials(settings.accessKey(), settings.secretKey())
                .build();
    }

    @Override
    public void upload(String key, InputStream content, long size, String contentType) {
        try {
            minio.putObject(PutObjectArgs.builder().bucket(bucket).object(key).stream(content, size, -1L)
                    .contentType(contentType)
                    .build());
        } catch (MinioException e) {
            throw new StorageException("Upload failed for " + key, e);
        }
    }

    @Override
    public StoredFile download(String key) {
        try {
            GetObjectResponse response = minio.getObject(
                    GetObjectArgs.builder().bucket(bucket).object(key).build());
            String length = response.headers().get("Content-Length");
            return new StoredFile(
                    response, response.headers().get("Content-Type"), length == null ? -1 : Long.parseLong(length));
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new BusinessException(StorageErrorCode.STORAGE_FILE_NOT_FOUND);
            }
            throw new StorageException("Download failed for " + key, e);
        } catch (MinioException e) {
            throw new StorageException("Download failed for " + key, e);
        }
    }

    @Override
    public DownloadLink downloadUrl(String key) {
        Instant expiresAt = Instant.now().plus(linkExpiry);
        try {
            String url = presigner.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Http.Method.GET)
                    .bucket(bucket)
                    .object(key)
                    .expiry((int) linkExpiry.toSeconds(), TimeUnit.SECONDS)
                    .build());
            return new DownloadLink(url, expiresAt);
        } catch (MinioException e) {
            throw new StorageException("Could not presign " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            minio.removeObject(
                    RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (MinioException e) {
            throw new StorageException("Delete failed for " + key, e);
        }
    }

    boolean bucketExists() {
        try {
            return minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        } catch (MinioException e) {
            throw new StorageException("Could not check bucket " + bucket, e);
        }
    }

    void createBucket() {
        try {
            minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        } catch (MinioException e) {
            throw new StorageException("Could not create bucket " + bucket, e);
        }
    }

    String bucket() {
        return bucket;
    }
}
