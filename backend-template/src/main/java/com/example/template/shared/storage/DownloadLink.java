package com.example.template.shared.storage;

import java.time.Instant;

public record DownloadLink(String url, Instant expiresAt) {}
