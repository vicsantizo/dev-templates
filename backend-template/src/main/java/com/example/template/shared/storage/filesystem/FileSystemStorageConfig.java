package com.example.template.shared.storage.filesystem;

import com.example.template.shared.storage.StorageProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

/**
 * Active when {@code app.storage.type=filesystem}.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.storage.type", havingValue = "filesystem")
public class FileSystemStorageConfig {

    @Bean
    DownloadLinkSigner downloadLinkSigner(StorageProperties properties) {
        Assert.hasText(properties.filesystem().publicBaseUrl(), "app.storage.filesystem.public-base-url is required");
        return new DownloadLinkSigner(properties.filesystem().signingSecret());
    }

    @Bean
    FileSystemStorageService fileSystemStorageService(StorageProperties properties, DownloadLinkSigner signer) {
        return new FileSystemStorageService(properties, signer);
    }
}
