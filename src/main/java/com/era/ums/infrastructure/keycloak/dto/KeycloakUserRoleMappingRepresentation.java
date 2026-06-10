package com.era.ums.infrastructure.keycloak.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * Represents the full role-mappings response returned by Keycloak for a user.
 *
 * Sample Keycloak response from GET /users/{id}/role-mappings:
 * {
 *   "realmMappings": [ { "id": "...", "name": "offline_access", ... } ],
 *   "clientMappings": {
 *     "ums-client": {
 *       "id":       "client-uuid",
 *       "client":   "ums-client",
 *       "mappings": [ { "id": "...", "name": "BRANCH_MANAGER", "composite": true, ... } ]
 *     }
 *   }
 * }
 *
 * clientMappings is keyed by client name (not UUID) in Keycloak's response.
 * Each value contains the client id and the list of directly assigned roles.
 *
 * Note: this endpoint returns DIRECT assignments only for client roles.
 * Group-inherited roles are surfaced separately via the groups endpoint.
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeycloakUserRoleMappingRepresentation {

    private List<KeycloakRoleRepresentation> realmMappings;

    /**
     * Map of clientName → ClientMapping.
     * clientName is the human-readable client name (e.g. "ums-client"),
     * not the UUID.
     */
    private Map<String, ClientMapping> clientMappings;

    @Getter
    @Setter
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ClientMapping {
        private String id;       // client UUID
        private String client;   // client name
        private List<KeycloakRoleRepresentation> mappings;
    }
}
