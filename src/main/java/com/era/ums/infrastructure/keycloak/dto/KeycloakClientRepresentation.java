package com.era.ums.infrastructure.keycloak.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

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
public class KeycloakClientRepresentation {

    private String id;        // internal Keycloak UUID
    private String clientId;  // human-facing client identifier, e.g. "account"
    private String name;      // friendly display name (may be null)
}
