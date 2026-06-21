/*
package com.era.ums.modules.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

*/
/**
 * Issues and verifies short-lived HMAC-SHA256 signed tokens that authorize a
 * temporary-password reset without requiring a second Keycloak login call.
 * This avoids double-incrementing Keycloak's brute-force counter.
 *//*

@Service
public class PasswordResetTokenService {

    private final byte[] secretKey;
    private final int expiryMinutes;

    public PasswordResetTokenService(
            @Value("${ums.security.password-reset-token-secret}") String secret,
            @Value("${ums.security.password-reset-token-expiry-minutes:15}") int expiryMinutes) {
        this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
        this.expiryMinutes = expiryMinutes;
    }

    public String generate(String keycloakUserId, String username) {
        long expiry = Instant.now().plus(expiryMinutes, ChronoUnit.MINUTES).getEpochSecond();
        String payload = keycloakUserId + "|" + username + "|" + expiry;
        String encodedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return encodedPayload + "." + hmacHex(payload);
    }

    public Claims verify(String token) {
        if (token == null) {
            throw new IllegalArgumentException("Password reset token is required");
        }
        String[] parts = token.split("\\.", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid password reset token");
        }

        String payload;
        try {
            payload = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid password reset token");
        }

        String expectedSig = hmacHex(payload);
        if (!MessageDigest.isEqual(expectedSig.getBytes(StandardCharsets.UTF_8),
                parts[1].getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("Invalid password reset token");
        }

        String[] segments = payload.split("\\|", 3);
        if (segments.length != 3) {
            throw new IllegalArgumentException("Invalid password reset token");
        }

        long expiry;
        try {
            expiry = Long.parseLong(segments[2]);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid password reset token");
        }

        if (Instant.now().getEpochSecond() > expiry) {
            throw new IllegalArgumentException("Password reset token has expired. Please log in again.");
        }

        return new Claims(segments[0], segments[1]);
    }

    private String hmacHex(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("HmacSHA256 is unavailable", ex);
        }
    }

    public record Claims(String keycloakUserId, String username) {}
}
*/
