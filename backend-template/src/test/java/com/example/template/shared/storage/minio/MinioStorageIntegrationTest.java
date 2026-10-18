package com.example.template.shared.storage.minio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.template.MinioTestcontainersConfiguration;
import com.example.template.shared.api.BusinessException;
import com.example.template.shared.storage.DownloadLink;
import com.example.template.shared.storage.StorageErrorCode;
import com.example.template.shared.storage.StorageService;
import com.example.template.shared.storage.StoredFile;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The MinIO backend against a real MinIO, through the StorageService interface features use.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(MinioTestcontainersConfiguration.class)
class MinioStorageIntegrationTest {

    @Autowired
    StorageService storage;

    @Autowired
    MockMvc mvc;

    @Test
    void theMinioImplementationIsActive() {
        assertThat(storage).isInstanceOf(MinioStorageService.class);
    }

    @Test
    void uploadThenDownloadReturnsTheSameBytesAndType() throws Exception {
        byte[] bytes = "hello minio".getBytes();
        storage.upload("test/1/roundtrip", new ByteArrayInputStream(bytes), bytes.length, "text/plain");

        try (StoredFile file = storage.download("test/1/roundtrip")) {
            assertThat(file.content().readAllBytes()).isEqualTo(bytes);
            assertThat(file.contentType()).isEqualTo("text/plain");
            assertThat(file.size()).isEqualTo(bytes.length);
        }
    }

    @Test
    void downloadLinkWorksWithoutCredentials() throws Exception {
        byte[] bytes = "presigned".getBytes();
        storage.upload("test/1/link", new ByteArrayInputStream(bytes), bytes.length, "text/plain");

        DownloadLink link = storage.downloadUrl("test/1/link");
        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpResponse<byte[]> response = http.send(
                    HttpRequest.newBuilder(URI.create(link.url())).build(), HttpResponse.BodyHandlers.ofByteArray());
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).isEqualTo(bytes);
        }
    }

    @Test
    void missingFileIsAStorageError() {
        assertThatThrownBy(() -> storage.download("test/1/missing"))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(StorageErrorCode.STORAGE_FILE_NOT_FOUND));
    }

    @Test
    void deleteRemovesTheFile() {
        storage.upload("test/1/gone", new ByteArrayInputStream(new byte[] {1}), 1, "application/octet-stream");
        storage.delete("test/1/gone");

        assertThatThrownBy(() -> storage.download("test/1/gone")).isInstanceOf(BusinessException.class);
    }

    @Test
    void filesystemDownloadEndpointDoesNotExistWithMinio() throws Exception {
        mvc.perform(get("/api/storage/files")
                        .param("key", "x")
                        .param("expires", "1")
                        .param("signature", "x"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }
}
