package com.example.template.shared.storage.filesystem;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.util.Assert;

/**
 * HMAC-SHA256 signatures for filesystem download links, so a link works only for its key and until it expires.
 */
class DownloadLinkSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec secret;

    DownloadLinkSigner(String secret) {
        Assert.isTrue(
                secret != null && secret.length() >= 32,
                "app.storage.filesystem.signing-secret must be at least 32 characters");
        this.secret = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    String sign(String key, long expiresEpochSecond) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(secret);
            byte[] digest = mac.doFinal((key + "\n" + expiresEpochSecond).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException(e);
        }
    }

    boolean isValid(String key, long expiresEpochSecond, String signature) {
        byte[] expected = sign(key, expiresEpochSecond).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.UTF_8));
    }
}
