package com.era.ums.modules.consent.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * A single consent granted by a user to a client.
 * Returned by the per-user consents API.
 */
@Getter
@Builder
public class ConsentResponse {

    private String clientId;
    private String clientName;
    private List<String> grantedScopes;
    private String createdDate;       // ISO 8601 UTC, or null if not provided by Keycloak
    private String lastUpdatedDate;   // ISO 8601 UTC, or null if not provided by Keycloak
}
