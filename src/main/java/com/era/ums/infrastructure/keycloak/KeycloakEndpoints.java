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

    public static String adminRealmUrl(KeycloakProperties properties) {
        return properties.getAuthServerUrl() + ADMIN_SEGMENT + properties.getRealm();
    }

    public static String adminBruteForceUserUrl(KeycloakProperties properties, String userId) {
        return adminRealmUrl(properties) + "/attack-detection/brute-force/users/" + userId;
    }

    public static String adminBruteForceUsersUrl(KeycloakProperties properties) {
        return adminRealmUrl(properties) + "/attack-detection/brute-force/users";
    }
}
