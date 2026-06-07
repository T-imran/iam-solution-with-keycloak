package com.era.ums.infrastructure.keycloak;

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

    public static String adminUserByIdUrl(KeycloakProperties properties, String keycloakId) {
        return adminUsersUrl(properties) + "/" + keycloakId;
    }

    public static String resetPasswordUrl(KeycloakProperties properties, String keycloakId) {
        return adminUserByIdUrl(properties, keycloakId) + "/reset-password";
    }
}
