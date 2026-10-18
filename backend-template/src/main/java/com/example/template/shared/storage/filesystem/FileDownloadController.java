package com.example.template.shared.storage.filesystem;

import com.example.template.shared.api.BusinessException;
import com.example.template.shared.storage.StorageErrorCode;
import com.example.template.shared.storage.StorageService;
import com.example.template.shared.storage.StoredFile;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves files for signed filesystem download links. Only exists when {@code app.storage.type=filesystem};
 * with MinIO, links go straight to the store.
 */
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storage.type", havingValue = "filesystem")
class FileDownloadController {

    private final StorageService storage;
    private final DownloadLinkSigner signer;

    @GetMapping(FileSystemStorageService.DOWNLOAD_PATH)
    ResponseEntity<InputStreamResource> download(
            @RequestParam String key, @RequestParam long expires, @RequestParam String signature) {
        if (!signer.isValid(key, expires, signature)) {
            throw new BusinessException(StorageErrorCode.STORAGE_LINK_INVALID);
        }
        if (Instant.now().getEpochSecond() > expires) {
            throw new BusinessException(StorageErrorCode.STORAGE_LINK_EXPIRED);
        }
        StoredFile file = storage.download(key);
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(
                        file.contentType() == null
                                ? MediaType.APPLICATION_OCTET_STREAM
                                : MediaType.parseMediaType(file.contentType()));
        if (file.size() >= 0) {
            response.contentLength(file.size());
        }
        return response.body(new InputStreamResource(file.content()));
    }
}
