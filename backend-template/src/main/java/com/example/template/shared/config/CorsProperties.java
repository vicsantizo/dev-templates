package com.example.template.shared.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Browser origins allowed to call {@code /api/**} under {@code app.cors}. An empty list turns CORS off,
 * which is right when the frontend is served from the same origin as the API.
 *
 * @param allowedOrigins exact origins, e.g. {@code http://localhost:5173}; no wildcards
 */
@ConfigurationProperties("app.cors")
public record CorsProperties(
        @DefaultValue List<String> allowedOrigins,
        @DefaultValue("1h") Duration maxAge) {}
