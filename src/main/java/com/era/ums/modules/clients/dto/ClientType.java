package com.era.ums.modules.clients.dto;

import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;

import java.util.Optional;

public enum ClientType {

    SERVICE,  // machine-to-machine client (e.g. backend service)
    WEB_APP;   // browser-based application (e.g. frontend app)


    // need a form method to convert from the incoming string value in the request to the enum
     public static ClientType fromString(String type) {
         return switch (type.toUpperCase()) {
             case "SERVICE" -> SERVICE;
             case "WEB_APP" -> WEB_APP;
             default -> throw new IllegalArgumentException("Unknown client type: " + type);
         };
     }

     // helper method to determine client type from Keycloak representation
     public static Optional<ClientType> fromObject(KeycloakClientRepresentation r) {
         // skip anything not created by UMS
         if (r.getAttributes() == null || !"true".equals(r.getAttributes().get("ums-managed"))) {
             return Optional.empty();
         }

         if (Boolean.TRUE.equals(r.getServiceAccountsEnabled())) return Optional.of(SERVICE);
         if (Boolean.TRUE.equals(r.getPublicClient()))           return Optional.of(WEB_APP);
         return Optional.empty();
     }
}
