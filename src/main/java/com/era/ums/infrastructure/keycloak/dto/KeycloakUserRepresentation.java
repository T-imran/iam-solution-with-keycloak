package com.era.ums.infrastructure.keycloak.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * Represents a user object returned by the Keycloak Admin API.
 *
 * @JsonIgnoreProperties(ignoreUnknown = true) is intentional —
 * Keycloak returns many fields we don't use. We only map what we need.
 * If a new Keycloak version adds or renames fields, this won't break.
 */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class KeycloakUserRepresentation {

    private String id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Boolean enabled;
    private Boolean emailVerified;
    private Long createdTimestamp;
    private List<String> requiredActions;
    private Map<String, Object> bruteForceStatus;

    // Custom attributes stored via Keycloak user attributes
    // e.g. mobileNumber is stored here as { "mobileNumber": ["01XXXXXXXXX"] }
    private Map<String, List<String>> attributes;

    /**
     * Convenience method to read a single-value attribute safely.
     * Keycloak stores all attributes as List<String> even for single values.
     */
    public String getAttribute(String key) {
        if (attributes == null || !attributes.containsKey(key)) {
            return null;
        }
        List<String> values = attributes.get(key);
        return (values != null && !values.isEmpty()) ? values.get(0) : null;
    }


}

