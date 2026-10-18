package com.example.template.features.example.dto;

import com.example.template.features.example.entity.Example;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record ExampleResponse(
        @NotNull String id,
        @NotNull String name,
        String description,
        AttachmentInfo attachment,
        @NotNull Instant createdAt) {

    public record AttachmentInfo(
            @NotNull String fileName,
            String contentType,
            @NotNull long size) {}

    public static ExampleResponse from(Example example) {
        Example.Attachment attachment = example.attachment();
        return new ExampleResponse(
                example.id(),
                example.name(),
                example.description(),
                attachment == null
                        ? null
                        : new AttachmentInfo(attachment.fileName(), attachment.contentType(), attachment.size()),
                example.createdAt());
    }
}
