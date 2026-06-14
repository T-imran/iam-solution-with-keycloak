package com.era.ums.infrastructure.keycloak.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

/**
 * Represents a client (application) object returned by the Keycloak Admin API.
 *
 * GET /admin/realms/{realm}/clients returns a list of these.
 * Used to resolve a human-readable client name from the clientId string,
 * since the consent representation only carries the clientId.
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public class KeycloakClientRepresentation {

    private String id;        // internal Keycloak UUID

    private String clientId;  // human-facing client identifier, e.g. "account"

    private String name;      // friendly display name (may be null)

    private String description;

    private Boolean enabled;

    private Boolean publicClient;

    private Boolean serviceAccountsEnabled;

    private Boolean standardFlowEnabled;

    private Boolean directAccessGrantsEnabled;

    private Map<String, String> attributes;
}
