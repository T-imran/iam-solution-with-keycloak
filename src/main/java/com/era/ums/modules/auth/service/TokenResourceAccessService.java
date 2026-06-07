package com.era.ums.modules.auth.service;

import com.era.ums.shared.exception.KeycloakSyncException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;
import java.util.Map;

@Service
public class TokenResourceAccessService {

    private final ObjectMapper objectMapper;

    public TokenResourceAccessService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean hasClientAccess(String accessToken, String clientId) {
        Map<String, Object> claims = extractClaims(accessToken);
        Object resourceAccessObject = claims.get("resource_access");

        if (!(resourceAccessObject instanceof Map<?, ?> resourceAccess)) {
            return false;
        }

        Object clientAccessObject = resourceAccess.get(clientId);
        if (!(clientAccessObject instanceof Map<?, ?> clientAccess)) {
            return false;
        }

        Object rolesObject = clientAccess.get("roles");
        return rolesObject instanceof Collection<?> roles && !roles.isEmpty();
    }

    private Map<String, Object> extractClaims(String accessToken) {
        try {
            String[] tokenParts = accessToken.split("\\.");
            if (tokenParts.length < 2) {
                throw new KeycloakSyncException("Access token format is invalid");
            }

            byte[] decodedPayload = Base64.getUrlDecoder().decode(tokenParts[1]);
            String payloadJson = new String(decodedPayload, StandardCharsets.UTF_8);
            return objectMapper.readValue(payloadJson, new TypeReference<>() {
            });
        } catch (IllegalArgumentException ex) {
            throw new KeycloakSyncException("Failed to decode Keycloak access token", ex);
        } catch (Exception ex) {
            throw new KeycloakSyncException("Failed to parse Keycloak access token claims", ex);
        }
    }
}
