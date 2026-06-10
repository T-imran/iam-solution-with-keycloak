package com.era.ums.infrastructure.keycloak.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Represents a user consent object returned by the Keycloak Admin API.
 *
 * GET /admin/realms/{realm}/users/{id}/consents returns a list of these.
 * Keycloak names the granted scopes field "grantedClientScopes" — we expose
 * it to the API surface as "grantedScopes" via the module DTO.
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeycloakConsentRepresentation {

    private String clientId;
    private List<String> grantedClientScopes;
    private Long createdDate;       // epoch milliseconds
    private Long lastUpdatedDate;   // epoch milliseconds
}
