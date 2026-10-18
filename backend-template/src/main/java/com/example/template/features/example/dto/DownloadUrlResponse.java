package com.example.template.features.example.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record DownloadUrlResponse(
        @NotNull String url, @NotNull Instant expiresAt) {}
