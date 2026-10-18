package com.example.template.features.example.service;

import com.example.template.features.example.dto.CreateExampleRequest;
import com.example.template.features.example.dto.DownloadUrlResponse;
import com.example.template.features.example.entity.Example;
import com.example.template.features.example.error.ExampleErrorCode;
import com.example.template.features.example.repository.ExampleRepository;
import com.example.template.shared.api.BusinessException;
import com.example.template.shared.storage.DownloadLink;
import com.example.template.shared.storage.StorageService;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ExampleService {

    private final ExampleRepository repository;
    private final StorageService storage;

    public Example create(CreateExampleRequest request) {
        return repository.save(new Example(null, request.name(), request.description(), null, Instant.now()));
    }

    public Example get(String id) {
        return repository.findById(id).orElseThrow(() -> new BusinessException(ExampleErrorCode.EXAMPLE_NOT_FOUND));
    }

    public Page<Example> list(int page, int size) {
        return repository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    /** Replaces the attachment; the previous object is removed from storage. */
    public Example attach(String id, MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(ExampleErrorCode.EXAMPLE_ATTACHMENT_EMPTY);
        }
        Example example = get(id);
        String objectKey = "example/%s/%s".formatted(id, UUID.randomUUID());
        try (InputStream content = file.getInputStream()) {
            storage.upload(objectKey, content, file.getSize(), file.getContentType());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Example updated = repository.save(example.withAttachment(
                new Example.Attachment(objectKey, file.getOriginalFilename(), file.getContentType(), file.getSize())));
        if (example.attachment() != null) {
            storage.delete(example.attachment().objectKey());
        }
        return updated;
    }

    public DownloadUrlResponse attachmentUrl(String id) {
        Example example = get(id);
        if (example.attachment() == null) {
            throw new BusinessException(ExampleErrorCode.EXAMPLE_ATTACHMENT_NOT_FOUND);
        }
        DownloadLink link = storage.downloadUrl(example.attachment().objectKey());
        return new DownloadUrlResponse(link.url(), link.expiresAt());
    }

    /** A file lives as long as the record that owns it. */
    public void delete(String id) {
        Example example = get(id);
        repository.delete(example);
        if (example.attachment() != null) {
            storage.delete(example.attachment().objectKey());
        }
    }
}
