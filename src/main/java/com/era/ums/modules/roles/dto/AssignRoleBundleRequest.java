package com.era.ums.modules.roles.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;

@Getter
public class AssignRoleBundleRequest {

    /**
     * The client UUID that owns the role bundle.
     * Groups are realm-level but role bundles are client-scoped —
     * we need the clientUuid to resolve the bundle via the Keycloak
     * role-mappings/clients/{clientUuid} endpoint.
     */
    @NotBlank(message = "Client UUID is required")
    private String clientUuid;

    /**
     * The name of the role bundle (composite client role) to assign.
     * Must match an existing composite role in the given client.
     */
    @NotBlank(message = "Role bundle name is required")
    private String roleName;
}

