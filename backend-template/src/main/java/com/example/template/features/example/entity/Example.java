package com.example.template.features.example.entity;

import java.time.Instant;
import lombok.With;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("examples")
public record Example(
        @Id String id,
        String name,
        String description,
        @With Attachment attachment,
        Instant createdAt) {

    /** File metadata lives here; the bytes live in MinIO under {@code objectKey}. */
    public record Attachment(String objectKey, String fileName, String contentType, long size) {}
}
