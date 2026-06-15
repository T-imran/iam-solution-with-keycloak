package com.era.ums.infrastructure.keycloak.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

/**
 * Represents a role object returned by the Keycloak Admin API.
 * Used for both realm roles and client roles (permissions and bundles).
 *
 * Sample Keycloak response:
 * {
 *   "id": "role-uuid",
 *   "name": "USER_CREATE",
 *   "description": "Permission to create users",
 *   "composite": false,
 *   "clientRole": true,
 *   "containerId": "client-uuid"
 * }
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeycloakRoleRepresentation {

    private String id;
    private String name;
    private String description;
    private Boolean composite;    // true if this role bundles other roles
    private Boolean clientRole;   // true for client roles, false for realm roles
    private String containerId;   // client UUID for client roles
}