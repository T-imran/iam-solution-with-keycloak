package com.era.ums.infrastructure.keycloak;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Central place for all Keycloak endpoint URLs used by the backend.
 * Keep URL/path composition here so clients don't duplicate strings.
 */
public final class KeycloakEndpoints {

    private static final String REALMS_SEGMENT = "/realms/";
    private static final String PROTOCOL_SEGMENT = "/protocol/openid-connect";
    private static final String TOKEN_SEGMENT = "/token";
    private static final String ADMIN_SEGMENT = "/admin/realms/";
    private static final String USERS_SEGMENT = "/users";
    private static final String COUNT_SEGMENT = "/count";

    private KeycloakEndpoints() {
    }

    public static String tokenUrl(KeycloakProperties properties) {
        return properties.getAuthServerUrl()
                + REALMS_SEGMENT
                + properties.getRealm()
                + PROTOCOL_SEGMENT
                + TOKEN_SEGMENT;
    }

    public static String logoutUrl(KeycloakProperties properties) {
        return properties.getAuthServerUrl()
                + REALMS_SEGMENT
                + properties.getRealm()
                + PROTOCOL_SEGMENT
                + "/logout";
    }

    public static String adminUsersUrl(KeycloakProperties properties) {
        return properties.getAuthServerUrl()
                + ADMIN_SEGMENT
                + properties.getRealm()
                + USERS_SEGMENT;
    }

    public static String adminUsersCountUrl(KeycloakProperties properties) {
        return adminUsersUrl(properties) + COUNT_SEGMENT;
    }

    public static String adminUserByIdUrl(KeycloakProperties properties, String keycloakId) {
        return adminUsersUrl(properties) + "/" + keycloakId;
    }

    public static String adminUserResetPasswordUrl(KeycloakProperties properties, String keycloakId) {
        return adminUserByIdUrl(properties, keycloakId) + "/reset-password";
    }

    public static String adminUserCredentialsUrl(KeycloakProperties properties, String keycloakId) {
        return adminUserByIdUrl(properties, keycloakId) + "/credentials";
    }

    public static String adminUserSearchUrl(KeycloakProperties props,
                                             String param, String value) {
        return adminUsersUrl(props) + "?" + param + "=" +
                URLEncoder.encode(value, StandardCharsets.UTF_8) + "&exact=true";
    }

    public static String adminUserAttributeSearchUrl(KeycloakProperties props, String param, String value) {
        return adminUsersUrl(props) + "?q=" + param + ":" +
                URLEncoder.encode(value, StandardCharsets.UTF_8) + "&exact=true";
    }


    public static String adminUsersListUrl(KeycloakProperties props,
                                           String search,
                                           String username,
                                           String email,
                                           int page,
                                           int size) {
        StringBuilder url = new StringBuilder(adminUsersUrl(props));

        // Keycloak uses offset-based pagination:
        // first = the record offset (not page number)
        // max   = number of records to return
        url.append("?first=").append(page * size);
        url.append("&max=").append(size);

        if (search != null && !search.isBlank()) {
            url.append("&search=")
                    .append(URLEncoder.encode(search.trim(), StandardCharsets.UTF_8));
        }
        if (username != null && !username.isBlank()) {
            url.append("&username=")
                    .append(URLEncoder.encode(username.trim(), StandardCharsets.UTF_8));
        }
        if (email != null && !email.isBlank()) {
            url.append("&email=")
                    .append(URLEncoder.encode(email.trim(), StandardCharsets.UTF_8));
        }

        return url.toString();
    }

    public static String adminUsersCountUrl(KeycloakProperties props,
                                            String search,
                                            String username,
                                            String email) {
        StringBuilder url = new StringBuilder(adminUsersCountUrl(props)).append("?");

        boolean hasParam = false;

        if (search != null && !search.isBlank()) {
            url.append("search=")
                    .append(URLEncoder.encode(search.trim(), StandardCharsets.UTF_8));
            hasParam = true;
        }
        if (username != null && !username.isBlank()) {
            if (hasParam) url.append("&");
            url.append("username=")
                    .append(URLEncoder.encode(username.trim(), StandardCharsets.UTF_8));
            hasParam = true;
        }
        if (email != null && !email.isBlank()) {
            if (hasParam) url.append("&");
            url.append("email=")
                    .append(URLEncoder.encode(email.trim(), StandardCharsets.UTF_8));
        }

        return url.toString();
    }

    public static String resetPasswordUrl(KeycloakProperties properties, String keycloakId) {
        return adminUserByIdUrl(properties, keycloakId) + "/reset-password";
    }

    /**
     * All consents granted by a specific user.
     * GET /admin/realms/{realm}/users/{userId}/consents → list of consents
     */
    public static String adminUserConsentsUrl(KeycloakProperties properties, String userId) {
        return adminUserByIdUrl(properties, userId) + "/consents";
    }

    /**
     * A specific user's consent for a specific client.
     * DELETE /admin/realms/{realm}/users/{userId}/consents/{clientId} → revoke
     * NOTE: the path segment is the clientId string, not the internal UUID.
     */
    public static String adminUserConsentUrl(KeycloakProperties properties, String userId, String clientId) {
        return adminUserConsentsUrl(properties, userId) + "/"
                + URLEncoder.encode(clientId, StandardCharsets.UTF_8);
    }

    /**
     * All clients (applications) registered in the realm.
     * GET /admin/realms/{realm}/clients → used to resolve client display names.
     */
    public static String adminClientsUrl(KeycloakProperties properties) {
        return adminRealmUrl(properties) + "/clients";
    }

    /**
     * Returns a paginated list of clients with optional search.
     * GET /admin/realms/{realm}/clients?max={fetchSize}
     * @param props
     * @param fetchSize
     * @return
     */
    public static String adminClientsUrl(KeycloakProperties props,
                                         int fetchSize) {

        StringBuilder url = new StringBuilder(adminClientsUrl(props))
                .append("?max=").append(fetchSize);


        return url.toString();
    }

    public static String adminRealmUrl(KeycloakProperties properties) {
        return properties.getAuthServerUrl() + ADMIN_SEGMENT + properties.getRealm();
    }

    public static String adminBruteForceUserUrl(KeycloakProperties properties, String userId) {
        return adminRealmUrl(properties) + "/attack-detection/brute-force/users/" + userId;
    }

    public static String adminBruteForceUsersUrl(KeycloakProperties properties) {
        return adminRealmUrl(properties) + "/attack-detection/brute-force/users";
    }

    public static String adminBruteForceStatusUrl(KeycloakProperties properties, String userId) {
        return properties.getAuthServerUrl()
                + ADMIN_SEGMENT
                + properties.getRealm()
                + "/attack-detection/brute-force/users/"
                + userId;
    }

    /**
     * All active sessions for a specific client with pagination.
     * GET /admin/realms/{realm}/clients/{clientUuid}/user-sessions
     *
     * NOTE: Keycloak requires the internal client UUID here,
     * NOT the clientId string (like "ums-backend").
     * The frontend must pass the UUID from the client list.
     */
    public static String clientSessionsUrl(KeycloakProperties props,
                                           String clientUuid,
                                           int page,
                                           int size) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/clients/" + clientUuid
                + "/user-sessions"
                + "?first=" + (page * size)
                + "&max=" + size;
    }

    /**
     * Count of active sessions for a specific client.
     * GET /admin/realms/{realm}/clients/{clientUuid}/user-sessions/count
     * Returns a plain integer.
     */
    public static String clientSessionsCountUrl(KeycloakProperties props,
                                                String clientUuid) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/clients/" + clientUuid
                + "/session-count";
    }


    /**
     * All active sessions for a specific user.
     * GET  /admin/realms/{realm}/users/{keycloakId}/sessions  → list
     * DELETE /admin/realms/{realm}/users/{keycloakId}/sessions → terminate all
     */
    public static String userSessionsUrl(KeycloakProperties props, String keycloakId) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/users/" + keycloakId
                + "/sessions";
    }

    /**
     * Single session by ID.
     * DELETE /admin/realms/{realm}/sessions/{sessionId}
     */
    public static String sessionByIdUrl(KeycloakProperties props, String sessionId) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/sessions/" + sessionId;
    }

    /**
     * User logout endpoint — terminates all sessions for the user.
     * @param props
     * @param keycloakId
     * @return
     */

    public static String userLogoutUrl(
            KeycloakProperties props,
            String keycloakId
    ) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/users/" + keycloakId
                + "/logout";
    }


    /**
     * All client roles for a specific client.
     * GET  /admin/realms/{realm}/clients/{clientUuid}/roles
     * POST /admin/realms/{realm}/clients/{clientUuid}/roles
     */
    public static String clientRolesUrl(KeycloakProperties props, String clientUuid) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/clients/" + clientUuid
                + "/roles";
    }

    /**
     * Single client role by name.
     * GET    /admin/realms/{realm}/clients/{clientUuid}/roles/{roleName}
     * DELETE /admin/realms/{realm}/clients/{clientUuid}/roles/{roleName}
     */
    public static String clientRoleByNameUrl(KeycloakProperties props,
                                             String clientUuid,
                                             String roleName) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/clients/" + clientUuid
                + "/roles/" + URLEncoder.encode(roleName, StandardCharsets.UTF_8);
    }

    /**
     * Composites of a specific client role (bundle's assigned permissions).
     *
     * GET    /admin/realms/{realm}/clients/{clientUuid}/roles/{roleName}/composites
     *   → returns all roles assigned to this composite role
     *
     * POST   /admin/realms/{realm}/clients/{clientUuid}/roles/{roleName}/composites
     *   → assigns a list of roles as composites (bulk assign)
     *
     * DELETE /admin/realms/{realm}/clients/{clientUuid}/roles/{roleName}/composites
     *   → removes a list of roles from composites (single or bulk remove)
     */
    public static String roleCompositesUrl(KeycloakProperties props,
                                           String clientUuid,
                                           String roleName) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/clients/" + clientUuid
                + "/roles/" + URLEncoder.encode(roleName, StandardCharsets.UTF_8)
                + "/composites";
    }


    /**
     * All groups in the realm.
     * GET  /admin/realms/{realm}/groups          → list groups
     * POST /admin/realms/{realm}/groups          → create group
     */
    public static String groupsUrl(KeycloakProperties props) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/groups";
    }

    /**
     * Single group by id.
     * GET    /admin/realms/{realm}/groups/{groupId} → get group
     * DELETE /admin/realms/{realm}/groups/{groupId} → delete group
     */
    public static String groupByIdUrl(KeycloakProperties props, String groupId) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/groups/" + groupId;
    }

    /**
     * Client-scoped role mappings for a group.
     * GET    /admin/realms/{realm}/groups/{groupId}/role-mappings/clients/{clientUuid}
     *   → list role bundles assigned to this group from a specific client
     * POST   /admin/realms/{realm}/groups/{groupId}/role-mappings/clients/{clientUuid}
     *   → assign role bundles from a client to this group
     * DELETE /admin/realms/{realm}/groups/{groupId}/role-mappings/clients/{clientUuid}
     *   → remove role bundles from this group
     */
    public static String groupClientRoleMappingsUrl(KeycloakProperties props,
                                                    String groupId,
                                                    String clientUuid) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/groups/" + groupId
                + "/role-mappings/clients/" + clientUuid;
    }

    /**
     * Members of a group (users).
     * GET  /admin/realms/{realm}/groups/{groupId}/members → list members
     * Supports ?first={offset}&max={limit} query params for pagination.
     */
    public static String groupMembersUrl(KeycloakProperties props, String groupId) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/groups/" + groupId
                + "/members";
    }

    /**
     * Group membership for a specific user.
     * PUT    /admin/realms/{realm}/users/{keycloakId}/groups/{groupId} → add user to group
     * DELETE /admin/realms/{realm}/users/{keycloakId}/groups/{groupId} → remove user from group
     *
     * Note: Keycloak manages group membership from the user side, not the group side.
     */
    public static String userGroupMembershipUrl(KeycloakProperties props,
                                                String keycloakId,
                                                String groupId) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/users/" + keycloakId
                + "/groups/" + groupId;
    }

    /**
     * All role mappings for a user (direct + group-inherited, all clients + realm).
     * GET /admin/realms/{realm}/users/{keycloakId}/role-mappings
     *   → returns a composite view: { realmMappings, clientMappings, ... }
     */
    public static String userRoleMappingsUrl(KeycloakProperties props, String keycloakId) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/users/" + keycloakId
                + "/role-mappings";
    }

    /**
     * Client-scoped role mappings for a user (direct assignments only).
     * GET    /admin/realms/{realm}/users/{keycloakId}/role-mappings/clients/{clientUuid}
     * POST   /admin/realms/{realm}/users/{keycloakId}/role-mappings/clients/{clientUuid}
     * DELETE /admin/realms/{realm}/users/{keycloakId}/role-mappings/clients/{clientUuid}
     */
    public static String userClientRoleMappingsUrl(KeycloakProperties props,
                                                   String keycloakId,
                                                   String clientUuid) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/users/" + keycloakId
                + "/role-mappings/clients/" + clientUuid;
    }


    /**
     * Groups a user belongs to.
     * GET /admin/realms/{realm}/users/{keycloakId}/groups
     */
    public static String userGroupsUrl(KeycloakProperties props, String keycloakId) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/users/" + keycloakId
                + "/groups";
    }

    /**
     * All role mappings for a group (direct client roles assigned to the group).
     * GET /admin/realms/{realm}/groups/{groupId}/role-mappings
     * Returns the same structure as user role-mappings: { realmMappings, clientMappings }.
     */
    public static String groupRoleMappingsUrl(KeycloakProperties props, String groupId) {
        return groupByIdUrl(props, groupId) + "/role-mappings";
    }

    /**
     * Count of all clients (applications) registered in the realm.
     * GET /admin/realms/{realm}/clients/count
     * @param props
     * @return
     */
    public static String adminClientsCountUrl(KeycloakProperties props) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/clients/count";
    }


    /**
     * Returns a single client by its internal Keycloak UUID.
     * GET /admin/realms/{realm}/clients/{clientUuid}
     *
     * Deletes a client from Keycloak using its internal UUID.
     * DELETE /admin/realms/{realm}/clients/{clientUuid}
     *
     * Updates the enabled status of a Keycloak client.
     * PUT /admin/realms/{realm}/clients/{clientUuid}
     */
    public static String adminClientByUuidUrl(KeycloakProperties props, String clientUuid) {
        return props.getAuthServerUrl()
                + "/admin/realms/" + props.getRealm()
                + "/clients/" + clientUuid;
    }
}
