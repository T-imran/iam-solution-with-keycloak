package com.era.ums.modules.auth.service;

import com.era.ums.modules.auth.repository.AuthAuditLogRepository;
import com.era.ums.shared.enums.AuthEventType;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * HTTP + JWT context utilities for the auth module.
 * Audit writing is handled asynchronously by AuditEventPublisher + AuditEventListener.
 */
@Slf4j
@Service
public class AuthAuditService {

    private final AuthAuditLogRepository repository;
    private final HttpServletRequest request;

    public AuthAuditService(AuthAuditLogRepository repository, HttpServletRequest request) {
        this.repository = repository;
        this.request = request;
    }

    public String getCurrentDeviceId() {
        return truncate(request.getHeader("X-Device-ID"), 255);
    }

    public String getClientIp() {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public boolean hasSeenDevice(String keycloakUserId, String deviceId) {
        return repository.existsByKeycloakUserIdAndEventTypeAndDeviceId(
                keycloakUserId, AuthEventType.LOGIN_SUCCESS, deviceId);
    }

    /**
     * Decodes the JWT payload (no signature verification) to extract the 'sub' claim.
     * Safe to call with access tokens or refresh tokens.
     */
    public String extractSubFromJwt(String jwtToken) {
        return extractClaimFromJwt(jwtToken, "sub");
    }

    public String extractClaimFromJwt(String jwtToken, String claim) {
        if (jwtToken == null || jwtToken.isBlank()) return null;
        try {
            String[] parts = jwtToken.split("\\.");
            if (parts.length < 2) return null;
            String payload = parts[1];
            int mod = payload.length() % 4;
            if (mod != 0) payload += "=".repeat(4 - mod);
            String json = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
            return extractJsonStringValue(json, claim);
        } catch (Exception ex) {
            log.debug("Could not extract '{}' from JWT: {}", claim, ex.getMessage());
            return null;
        }
    }

    private String extractJsonStringValue(String json, String key) {
        String searchKey = "\"" + key + "\":\"";
        int idx = json.indexOf(searchKey);
        if (idx < 0) return null;
        int start = idx + searchKey.length();
        int end = json.indexOf("\"", start);
        return end > start ? json.substring(start, end) : null;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
