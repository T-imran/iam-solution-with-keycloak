package com.era.ums.modules.clients.service;


import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.modules.clients.dto.ClientType;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Translates a {@link ClientType} into the corresponding Keycloak client settings.
 * <p>
 * This is the single place where type-to-configuration mapping lives.
 * Callers receive a pre-configured {@link KeycloakClientRepresentation} with all
 * flags already set; they only need to populate identity fields (clientId, name, etc.).
 */

@Component
public class ClientTypeTemplateFactory {


    /**
     * Returns a representation pre-filled with Keycloak settings for the given type.
     * Identity fields (id, clientId, name, description) are left null and must be set
     * by the caller.
     */
    public KeycloakClientRepresentation templateFor(ClientType type) {
        return switch (type) {
            case SERVICE  -> serviceTemplate();
            case WEB_APP  -> webAppTemplate();
        };
    }

    // machine-to-machine: confidential, client_credentials, service account enabled
    private KeycloakClientRepresentation serviceTemplate() {
        return KeycloakClientRepresentation.builder()
                .enabled(true)
                .publicClient(false)
                .serviceAccountsEnabled(true)
                .standardFlowEnabled(false)
                .directAccessGrantsEnabled(true) // enable password grant
                .attributes(Map.of("ums-managed", "true"))
                .build();
    }

    // browser application: public, authorization code flow, no service account
    private KeycloakClientRepresentation webAppTemplate() {
        return KeycloakClientRepresentation.builder()
                .enabled(true)
                .publicClient(true)
                .serviceAccountsEnabled(false)
                .standardFlowEnabled(true)
                .directAccessGrantsEnabled(false) // enable password grant
                .attributes(Map.of("ums-managed", "true"))
                .build();
    }
}
