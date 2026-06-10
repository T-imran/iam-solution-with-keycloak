package com.era.ums.infrastructure.keycloak.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * Represents a group object returned by the Keycloak Admin API.
 *
 * Sample Keycloak response:
 * {
 *   "id":          "group-uuid",
 *   "name":        "Dhaka Branch Managers",
 *   "path":        "/Dhaka Branch Managers",
 *   "realmRoles":  ["offline_access"],
 *   "clientRoles": { "ums-client": ["BRANCH_MANAGER"] },
 *   "subGroups":   [],
 *   "attributes":  { "department": ["loans"] }
 * }
 *
 * clientRoles is a map of clientId → list of role names assigned to this group.
 * attributes  is a map of key     → list of values (Keycloak always wraps in list).
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeycloakGroupRepresentation {

    private String id;
    private String name;
    private String path;
    private List<String> realmRoles;
    private Map<String, List<String>> clientRoles;
    private List<KeycloakGroupRepresentation> subGroups;
    private Map<String, List<String>> attributes;
}
