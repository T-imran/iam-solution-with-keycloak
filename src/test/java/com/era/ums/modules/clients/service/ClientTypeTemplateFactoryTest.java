package com.era.ums.modules.clients.service;

import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.modules.clients.dto.ClientType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

/**
        * Verifies that each ClientType produces the correct Keycloak flag configuration.
        * This is the most important unit test in the module — a wrong template means
        * wrong security posture for onboarded clients.
        */
public class ClientTypeTemplateFactoryTest {

    private ClientTypeTemplateFactory factory;

    @BeforeEach
    void setUp() {
        factory = new ClientTypeTemplateFactory();
    }

    // -------------------------------------------------------------------------
    // SERVICE template
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("SERVICE template: confidential, service account, no browser flow")
    void serviceTemplate_hasCorrectFlags() {
        KeycloakClientRepresentation template = factory.templateFor(ClientType.SERVICE);

        assertThat(template.getEnabled()).isTrue();
        assertThat(template.getPublicClient()).isFalse();               // confidential
        assertThat(template.getServiceAccountsEnabled()).isTrue();      // client_credentials
        assertThat(template.getStandardFlowEnabled()).isFalse();        // no browser login
        assertThat(template.getDirectAccessGrantsEnabled()).isFalse();  // no password grant
    }

    // -------------------------------------------------------------------------
    // WEB_APP template
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("WEB_APP template: public, standard flow, no service account")
    void webAppTemplate_hasCorrectFlags() {
        KeycloakClientRepresentation template = factory.templateFor(ClientType.WEB_APP);

        assertThat(template.getEnabled()).isTrue();
        assertThat(template.getPublicClient()).isTrue();                 // public
        assertThat(template.getServiceAccountsEnabled()).isFalse();     // no service account
        assertThat(template.getStandardFlowEnabled()).isTrue();         // authorization code
        assertThat(template.getDirectAccessGrantsEnabled()).isFalse();  // no password grant
    }

    // -------------------------------------------------------------------------
    // Templates must differ
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("SERVICE and WEB_APP templates must differ on all security-critical flags")
    void templates_areDifferentFromEachOther() {
        KeycloakClientRepresentation service = factory.templateFor(ClientType.SERVICE);
        KeycloakClientRepresentation webApp = factory.templateFor(ClientType.WEB_APP);

        // These flags must be opposite between the two types
        assertThat(service.getPublicClient()).isNotEqualTo(webApp.getPublicClient());
        assertThat(service.getServiceAccountsEnabled()).isNotEqualTo(webApp.getServiceAccountsEnabled());
        assertThat(service.getStandardFlowEnabled()).isNotEqualTo(webApp.getStandardFlowEnabled());
    }
}
