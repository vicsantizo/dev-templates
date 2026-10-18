package com.example.template.shared.storage.filesystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.template.shared.storage.DownloadLink;
import com.example.template.shared.storage.StorageService;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The filesystem backend through the StorageService interface, plus its signed download endpoint.
 */
@SpringBootTest(
        properties = {
            "app.storage.type=filesystem",
            "app.storage.filesystem.public-base-url=http://localhost",
            "app.storage.filesystem.signing-secret=" + FileSystemStorageIntegrationTest.SECRET
        })
@AutoConfigureMockMvc
class FileSystemStorageIntegrationTest {

    static final String SECRET = "test-only-signing-secret-0123456789abcdef";

    @TempDir
    static Path root;

    @DynamicPropertySource
    static void storageRoot(DynamicPropertyRegistry registry) {
        registry.add("app.storage.filesystem.root", root::toString);
    }

    @Autowired
    StorageService storage;

    @Autowired
    MockMvc mvc;

    @Test
    void theFilesystemImplementationIsActive() {
        assertThat(storage).isInstanceOf(FileSystemStorageService.class);
    }

    @Test
    void fileIsWrittenToDiskAndServedThroughASignedLink() throws Exception {
        byte[] bytes = "hello disk".getBytes();
        storage.upload("test/1/served", new ByteArrayInputStream(bytes), bytes.length, "text/plain");
        assertThat(root.resolve("test/1/served")).exists();

        URI link = URI.create(storage.downloadUrl("test/1/served").url());
        assertThat(link.getPath()).isEqualTo("/api/storage/files");

        mvc.perform(get(link))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/plain"))
                .andExpect(content().bytes(bytes));
    }

    @Test
    void tamperedLinkIsRejected() throws Exception {
        storage.upload("test/1/tampered", new ByteArrayInputStream("secret".getBytes()), 6, "text/plain");
        String url = storage.downloadUrl("test/1/tampered").url();

        mvc.perform(get(URI.create(url.replaceAll("signature=[^&]+", "signature=forged"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("STORAGE_LINK_INVALID"));
    }

    @Test
    void expiredLinkIsRejected() throws Exception {
        storage.upload("test/1/expired", new ByteArrayInputStream("old".getBytes()), 3, "text/plain");
        long past = Instant.now().minusSeconds(60).getEpochSecond();
        String signature = new DownloadLinkSigner(SECRET).sign("test/1/expired", past);

        mvc.perform(get("/api/storage/files")
                        .param("key", "test/1/expired")
                        .param("expires", String.valueOf(past))
                        .param("signature", signature))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.error.code").value("STORAGE_LINK_EXPIRED"));
    }

    @Test
    void linkToADeletedFileIsNotFound() throws Exception {
        storage.upload("test/1/deleted", new ByteArrayInputStream("bye".getBytes()), 3, "text/plain");
        DownloadLink link = storage.downloadUrl("test/1/deleted");
        storage.delete("test/1/deleted");

        assertThat(Files.exists(root.resolve("test/1/deleted"))).isFalse();
        mvc.perform(get(URI.create(link.url())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("STORAGE_FILE_NOT_FOUND"));
    }
}
