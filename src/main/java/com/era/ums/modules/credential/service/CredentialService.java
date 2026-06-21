package com.era.ums.modules.credential.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.modules.credential.dto.CredentialDataResponse;
import com.era.ums.modules.credential.dto.CredentialItemResponse;
import com.era.ums.modules.credential.dto.ResetPasswordRequest;
import com.era.ums.modules.credential.dto.ResetPasswordResponse;
import com.era.ums.shared.auth.RoleValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class CredentialService {

    private final KeycloakSyncService keycloakSyncService;
    private final RoleValidator roleValidator;
    private final ObjectMapper objectMapper;

    public CredentialService(KeycloakSyncService keycloakSyncService, RoleValidator roleValidator, ObjectMapper objectMapper) {
        this.keycloakSyncService = keycloakSyncService;
        this.roleValidator = roleValidator;
        this.objectMapper = objectMapper;
    }

    public ResetPasswordResponse resetUserPassword(String keycloakId, ResetPasswordRequest request) {
        roleValidator.requireAdminAccess();

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        log.info("Resetting password for keycloakId: {}", keycloakId);
        keycloakSyncService.resetPassword(keycloakId, request.getPassword(), request.isTemporary());

        String message = request.isTemporary()
                ? "Temporary password set. User must change password on next login."
                : "Password reset successfully.";

        log.info("Password reset completed for keycloakId: {}", keycloakId);
        return new ResetPasswordResponse(message, request.isTemporary());
    }

    public List<CredentialItemResponse> listUserCredentials(String keycloakId) {
        roleValidator.requireAdminAccess();
        return keycloakSyncService.listUserCredentials(keycloakId)
                .stream()
                .map(this::toCredentialItemResponse)
                .toList();
    }

    private CredentialItemResponse toCredentialItemResponse(Map<String, Object> raw) {
        Long createdDate = raw.get("createdDate") instanceof Number n ? n.longValue() : null;
        String userLabel = toStr(raw.get("userLabel"));
        return CredentialItemResponse.builder()
                .id(toStr(raw.get("id")))
                .type(toStr(raw.get("type")))
                .userLabel(userLabel != null ? userLabel : "My password")
                .createdAt(createdDate != null ? Instant.ofEpochMilli(createdDate).toString() : null)
                .data(parseCredentialData(toStr(raw.get("credentialData"))))
                .build();
    }

    @SuppressWarnings("unchecked")
    private CredentialDataResponse parseCredentialData(String credentialDataJson) {
        if (credentialDataJson == null || credentialDataJson.isBlank()) return null;
        try {
            Map<String, Object> raw = objectMapper.readValue(
                    credentialDataJson, new com.fasterxml.jackson.core.type.TypeReference<>() {});
            return CredentialDataResponse.builder()
                    .algorithm(toStr(raw.get("algorithm")))
                    .hashIterations(raw.get("hashIterations") instanceof Number n ? n.intValue() : null)
                    .additionalParameters(raw.get("additionalParameters") instanceof Map<?, ?> m
                            ? (Map<String, Object>) m : null)
                    .build();
        } catch (Exception ex) {
            log.warn("Failed to parse credentialData: {}", ex.getMessage());
            return null;
        }
    }

    private String toStr(Object value) {
        return value == null ? null : value.toString();
    }
}