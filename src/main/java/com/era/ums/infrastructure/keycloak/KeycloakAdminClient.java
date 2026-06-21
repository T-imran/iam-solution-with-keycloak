package com.era.ums.infrastructure.keycloak;

import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakConsentRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakGroupRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakRoleRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakSessionRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.infrastructure.keycloak.dto.*;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.shared.enums.OtpRequestMethod;
import com.era.ums.shared.exception.DuplicateResourceException;
import com.era.ums.shared.exception.KeycloakSyncException;
import com.era.ums.shared.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class KeycloakAdminClient {

    private final KeycloakProperties keycloakProperties;
    private final RestClient restClient;

    private String cachedToken;
    private Instant tokenExpiresAt;
    private final Object tokenLock = new Object();

    public KeycloakAdminClient(KeycloakProperties keycloakProperties) {
        this.keycloakProperties = keycloakProperties;
        this.restClient = RestClient.create();
    }

    public String createUser(CreateUserRequest request) {
        String accessToken = getAdminAccessToken();

        Map<String, Object> payload = new HashMap<>();
        payload.put("username", request.getUsername());
        payload.put("email", request.getEmail());
        payload.put("firstName", request.getFirstName());
        payload.put("lastName", request.getLastName());
        // Always create as enabled — access control happens through
        // role assignment and approval flow, not account status at creation
        payload.put("enabled", true);
        payload.put("credentials", List.of(Map.of(
                "type", "password",
                "value", request.getPassword(),
                "temporary", true) // Boolean.TRUE.equals(request.getForceChangePassword()
        ));

        if (request.getMobileNumber() != null && !request.getMobileNumber().isBlank()) {
            payload.put("attributes", Map.of("mobileNumber", List.of(request.getMobileNumber())));
        }

//        if (Boolean.TRUE.equals(request.getForceChangePassword())) {
//            payload.put("requiredActions", List.of("UPDATE_PASSWORD"));
//        }

        // For simplicity, always require password update on first login since we generate a temporary password.
        payload.put("requiredActions", List.of("UPDATE_PASSWORD"));

        String createUserUrl = KeycloakEndpoints.adminUsersUrl(keycloakProperties);

        try {
            ResponseEntity<Void> response = restClient.post()
                    .uri(createUserUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();

            URI location = response.getHeaders().getLocation();
            if (location == null) {
                throw new KeycloakSyncException("Keycloak user created but location header was missing");
            }

            String[] segments = location.getPath().split("/");
            String keycloakId = segments[segments.length - 1];
            if (keycloakId.isBlank()) {
                throw new KeycloakSyncException("Keycloak user created but id could not be extracted");
            }

            return keycloakId;
        } catch (HttpClientErrorException.Conflict ex) {
            throw new DuplicateResourceException(
                    extractKeycloakErrorMessage(ex.getResponseBodyAsString()));
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to create user in Keycloak", ex);
        }
    }

    public List<KeycloakUserRepresentation> listUsers() {
        String accessToken = getAdminAccessToken();
        String listUsersUrl = KeycloakEndpoints.adminUsersUrl(keycloakProperties);

        try {
            List<KeycloakUserRepresentation> users = restClient.get()
                    .uri(listUsersUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });

            return users == null ? List.of() : users;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to list users from Keycloak", ex);
        }
    }

    public KeycloakUserRepresentation getUserByUsername(String username) {
        String accessToken = getAdminAccessToken();
        String searchUsersUrl = UriComponentsBuilder
                .fromUriString(KeycloakEndpoints.adminUsersUrl(keycloakProperties))
                .queryParam("username", username)
                .queryParam("exact", true)
                .toUriString();

        try {
            List<KeycloakUserRepresentation> users = restClient.get()
                    .uri(searchUsersUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });

            if (users == null || users.isEmpty()) {
                throw new ResourceNotFoundException("User not found with username: " + username);
            }

            return users.getFirst();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("User not found with username: " + username);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to fetch user from Keycloak by username", ex);
        }
    }

    public Optional<KeycloakUserRepresentation> findUserByIdentifier(String identifier, OtpRequestMethod requestMethod) {
        List<KeycloakUserRepresentation> users = listUsers();

        if (requestMethod == OtpRequestMethod.EMAIL) {
            return users.stream()
                    .filter(user -> user.getEmail() != null && user.getEmail().equalsIgnoreCase(identifier))
                    .findFirst();
        }

        return users.stream()
                .filter(user -> identifier.equals(readMobileNumber(user)))
                .findFirst();
    }

    public List<KeycloakUserRepresentation> listUsers(String search,
                                                      String username,
                                                      String email,
                                                      int page,
                                                      int size) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUsersListUrl(
                keycloakProperties, search, username, email, page, size);

        try {
            List<KeycloakUserRepresentation> users = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return users == null ? List.of() : users;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to list users from Keycloak", ex);
        }
    }

    public int getUserCount(String search, String username, String email) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUsersCountUrl(
                keycloakProperties, search, username, email);

        try {
            Integer count = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(Integer.class);   // Keycloak returns a plain integer
            return count == null ? 0 : count;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to get user count from Keycloak", ex);
        }
    }

    public KeycloakUserRepresentation getUser(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String getUserUrl = KeycloakEndpoints.adminUserByIdUrl(keycloakProperties, keycloakId);

        try {
            KeycloakUserRepresentation user = restClient.get()
                    .uri(getUserUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(KeycloakUserRepresentation.class);

            if (user == null) {
                throw new KeycloakSyncException("Keycloak user response was empty for id: " + keycloakId);
            }

            return user;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("User not found with keycloakId: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to fetch user from Keycloak", ex);
        }
    }

    public void updateUser(String keycloakId, UpdateUserRequest request) {
        String accessToken = getAdminAccessToken();
        String updateUserUrl = KeycloakEndpoints.adminUserByIdUrl(keycloakProperties, keycloakId);

        Map<String, Object> payload = new HashMap<>();
        if (request.getUsername() != null) {
            payload.put("username", request.getUsername());
        }
        if (request.getEmail() != null) {
            payload.put("email", request.getEmail());
        }
        if (request.getFirstName() != null) {
            payload.put("firstName", request.getFirstName());
        }
        if (request.getLastName() != null) {
            payload.put("lastName", request.getLastName());
        }
        if (request.getIsActive() != null) {
            payload.put("enabled", request.getIsActive());
        }
        if (request.getMobileNumber() != null) {
            payload.put("attributes", Map.of("mobileNumber", List.of(request.getMobileNumber())));
        }

        try {
            restClient.put()
                    .uri(updateUserUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to update user in Keycloak", ex);
        }
    }

    public void disableUser(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String updateUserUrl = KeycloakEndpoints.adminUserByIdUrl(keycloakProperties, keycloakId);
        Map<String, Object> payload = Map.of("enabled", false);

        try {
            restClient.put()
                    .uri(updateUserUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to disable user in Keycloak", ex);
        }
    }

    public List<Map<String, Object>> listUserCredentials(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUserCredentialsUrl(keycloakProperties, keycloakId);

        try {
            List<Map<String, Object>> response = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return response != null ? response : List.of();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to list credentials for user: " + keycloakId, ex);
        }
    }

    public void resetUserPassword(String keycloakId, String newPassword, boolean temporary) {
        String accessToken = getAdminAccessToken();
        String resetPasswordUrl = KeycloakEndpoints.adminUserResetPasswordUrl(keycloakProperties, keycloakId);
        Map<String, Object> payload = Map.of(
                "type", "password",
                "value", newPassword,
                "temporary", temporary
        );

        try {
            restClient.put()
                    .uri(resetPasswordUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to reset user password in Keycloak", ex);
        }
    }

    public void clearUpdatePasswordRequiredAction(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String updateUserUrl = KeycloakEndpoints.adminUserByIdUrl(keycloakProperties, keycloakId);
        Map<String, Object> payload = Map.of("requiredActions", List.of());

        try {
            restClient.put()
                    .uri(updateUserUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to clear required actions in Keycloak", ex);
        }
    }

    public boolean existsByUsername(String username) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUserSearchUrl(
                keycloakProperties, "username", username);

        try {
            List<KeycloakUserRepresentation> users = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return users != null && !users.isEmpty();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to check username existence", ex);
        }
    }

    public boolean existsByEmail(String email) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUserSearchUrl(
                keycloakProperties, "email", email);

        try {
            List<KeycloakUserRepresentation> users = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return users != null && !users.isEmpty();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to check email existence", ex);
        }
    }


    public boolean existsByMobileNumber(String mobileNumber) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUserAttributeSearchUrl(
                keycloakProperties, "mobileNumber", mobileNumber);

        try {
            List<KeycloakUserRepresentation> users = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return users != null && !users.isEmpty();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to check mobile number existence", ex);
        }
    }

    // TODO: replace with Spring OAuth2AuthorizedClientManager
    // when the system matures and proper OAuth2 client registration
    // config is warranted. Current synchronized approach is correct
    // for single-instance deployment but will need revisiting for
    // horizontal scaling (multiple instances need shared token cache,
    // e.g. Redis).
    private String getAdminAccessToken() {
        synchronized (tokenLock) {
            if (cachedToken != null
                    && tokenExpiresAt != null
                    && Instant.now().isBefore(tokenExpiresAt.minusSeconds(10))) {
                return cachedToken;
            }

            String tokenUrl = KeycloakEndpoints.tokenUrl(keycloakProperties);

            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", keycloakProperties.getAdmin().getClientId());
            form.add("client_secret", keycloakProperties.getAdmin().getClientSecret());

            try {
                Map<String, Object> response = restClient.post()
                        .uri(tokenUrl)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form)
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {});

                if (response == null || response.get("access_token") == null) {
                    throw new KeycloakSyncException(
                            "Keycloak token response did not include access_token");
                }

                int expiresIn = response.get("expires_in") != null
                        ? Integer.parseInt(response.get("expires_in").toString())
                        : 60;

                cachedToken = response.get("access_token").toString();
                tokenExpiresAt = Instant.now().plusSeconds(expiresIn);

                return cachedToken;

            } catch (RestClientException ex) {
                cachedToken = null;
                tokenExpiresAt = null;
                throw new KeycloakSyncException(
                        "Failed to get Keycloak admin token", ex);
            }
        }
    }

    public void resetPassword(String keycloakId, String newPassword, boolean temporary) {
        String accessToken = getAdminAccessToken();
        String resetPasswordUrl = KeycloakEndpoints.resetPasswordUrl(keycloakProperties, keycloakId);

        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "password");
        payload.put("value", newPassword);
        payload.put("temporary", temporary);

        try {
            restClient.put()
                    .uri(resetPasswordUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("User not found in Keycloak with id: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to reset password in Keycloak", ex);
        }
    }

    public Map<String, Object> getBruteForceConfig() {
        String accessToken = getAdminAccessToken();
        String realmUrl = KeycloakEndpoints.adminRealmUrl(keycloakProperties);

        try {
            Map<String, Object> realm = restClient.get()
                    .uri(realmUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (realm == null) {
                throw new KeycloakSyncException("Empty response from Keycloak realm settings");
            }
            return realm;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to fetch realm settings from Keycloak", ex);
        }
    }

    public void updateBruteForceConfig(Map<String, Object> config) {
        String accessToken = getAdminAccessToken();
        String realmUrl = KeycloakEndpoints.adminRealmUrl(keycloakProperties);

        try {
            // GET full realm first, then merge only brute force fields and PUT back
            Map<String, Object> fullRealm = restClient.get()
                    .uri(realmUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (fullRealm == null) {
                throw new KeycloakSyncException("Failed to fetch realm before update");
            }

            // Merge brute force fields into the full realm
            fullRealm.putAll(config);

            restClient.put()
                    .uri(realmUrl)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(fullRealm)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            log.error("Keycloak realm PUT failed: {}", ex.getMessage());
            throw new KeycloakSyncException("Failed to update brute force config in Keycloak", ex);
        }
    }

    public Map<String, Object> getUserBruteForceStatus(String userId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminBruteForceUserUrl(keycloakProperties, userId);

        try {
            Map<String, Object> status = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return status == null ? Map.of() : status;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("User not found in Keycloak with id: " + userId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to fetch brute force status from Keycloak", ex);
        }
    }

    public void clearUserBruteForce(String userId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminBruteForceUserUrl(keycloakProperties, userId);

        try {
            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("User not found in Keycloak with id: " + userId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to clear brute force lock for user in Keycloak", ex);
        }
    }

    public void clearAllBruteForce() {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminBruteForceUsersUrl(keycloakProperties);

        try {
            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to clear all brute force locks in Keycloak", ex);
        }
    }

    public Map<String, Object> getBruteForceStatus(String userId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminBruteForceStatusUrl(keycloakProperties, userId);

        try {
            Map<String, Object> status = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return status == null ? Map.of() : status;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to fetch brute force status from Keycloak", ex);
        }
    }

    /**
     * Retrieves all consents granted by a user across all clients.
     * GET /admin/realms/{realm}/users/{userId}/consents
     */
    public List<KeycloakConsentRepresentation> getUserConsents(String userId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUserConsentsUrl(keycloakProperties, userId);

        try {
            List<KeycloakConsentRepresentation> consents = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return consents == null ? List.of() : consents;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("User not found in Keycloak with id: " + userId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to fetch user consents from Keycloak", ex);
        }
    }

    /**
     * Revokes a specific user's consent for a specific client.
     * DELETE /admin/realms/{realm}/users/{userId}/consents/{clientId}
     */
    public void revokeUserConsent(String userId, String clientId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUserConsentUrl(keycloakProperties, userId, clientId);

        try {
            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Consent not found for user: " + userId + " and client: " + clientId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to revoke user consent in Keycloak", ex);
        }
    }

    /**
     * Lists all clients (applications) in the realm.
     * GET /admin/realms/{realm}/clients
     * Used to resolve human-readable client names from clientId strings.
     */
    public List<KeycloakClientRepresentation> listClients() {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminClientsUrl(keycloakProperties);

        try {
            List<KeycloakClientRepresentation> clients = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return clients == null ? List.of() : clients;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to list clients from Keycloak", ex);
        }
    }

    /**
     * Lists all clients (applications) in the realm with pagination and optional search.
     * GET /admin/realms/{realm}/clients?max={fetchSize}
     * Used to resolve human-readable client names from clientId strings.
     */
    public List<KeycloakClientRepresentation> listClients(int fetchSize) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminClientsUrl(keycloakProperties,fetchSize);

        try {
            List<KeycloakClientRepresentation> clients = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            return clients == null ? List.of() : clients;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to list clients from Keycloak", ex);
        }
    }

    private String extractKeycloakErrorMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "User already exists";
        }
        int start = responseBody.indexOf("\"errorMessage\":\"");
        if (start == -1) return "User already exists";
        start += 16;
        int end = responseBody.indexOf("\"", start);
        if (end == -1) return "User already exists";
        return responseBody.substring(start, end);
    }

    private String readMobileNumber(KeycloakUserRepresentation user) {
        if (user.getAttributes() == null || user.getAttributes().get("mobileNumber") == null) {
            return null;
        }

        Object value = user.getAttributes().get("mobileNumber");
        if (value instanceof List<?> list && !list.isEmpty()) {
            Object first = list.getFirst();
            return first == null ? null : first.toString();
        }

        return value.toString();
    }

    /**
     * Enables or disables a user in Keycloak.
     * Keycloak automatically blocks login for disabled users.
     * This is the single method for all status changes — no separate
     * enable/disable methods needed since it's just a boolean toggle.
     */
    public void updateUserStatus(String keycloakId, boolean enabled) {

        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminUserByIdUrl(keycloakProperties, keycloakId);

        Map<String, Object> payload = new HashMap<>();
        payload.put("enabled", enabled);

        try {
            restClient.put()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found in Keycloak with id: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to update user status in Keycloak", ex);
        }
    }


    /**
     * Retrieves active sessions for a specific Keycloak client.
     * clientUuid is the internal Keycloak UUID of the client —
     * not the human-readable clientId string.
     */
    public List<KeycloakSessionRepresentation> listClientSessions(String clientUuid,
                                                                  int page,
                                                                  int size) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.clientSessionsUrl(
                keycloakProperties, clientUuid, page, size);

        try {
            List<KeycloakSessionRepresentation> sessions = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return sessions == null ? List.of() : sessions;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Client not found in Keycloak with uuid: " + clientUuid);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to retrieve sessions for client: " + clientUuid, ex);
        }
    }

    /**
     * Total count of active sessions for a specific client.
     * Used to build accurate pagination metadata.
     * Returns a plain integer — Keycloak does not wrap it in JSON.
     */
    public int getClientSessionCount(String clientUuid) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.clientSessionsCountUrl(
                keycloakProperties, clientUuid);

        try {
            // 1. Read the response as a Map instead of an Integer
            Map<String, Integer> response = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });

            // 2. Extract the "count" property from the JSON object
            return (response != null && response.containsKey("count")) ? response.get("count") : 0;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Client not found in Keycloak with uuid: " + clientUuid);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to get session count for client: " + clientUuid, ex);
        }
    }


    /**
     * Retrieves active sessions for a specific user with pagination.
     * Pagination is offset-based (first/max) to match other list endpoints.
     */
    public List<KeycloakSessionRepresentation> listUserSessions(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userSessionsUrl(keycloakProperties, keycloakId);

        try {
            List<KeycloakSessionRepresentation> sessions = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return sessions == null ? List.of() : sessions;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found in Keycloak with id: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to retrieve sessions for user: " + keycloakId, ex);
        }
    }


    /**
     * Terminates a single session by its session ID.
     * Keycloak immediately invalidates the token.
     * The user must re-authenticate to regain access.
     */
    public void terminateSession(String sessionId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.sessionByIdUrl(keycloakProperties, sessionId);

        try {
            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Session not found with id: " + sessionId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to terminate session: " + sessionId, ex);
        }
    }

    /**
     * Terminates ALL active sessions for a specific user.
     * Equivalent to forced logout across all devices.
     * The user must re-authenticate to regain access.
     */
    public void terminateAllUserSessions(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userLogoutUrl(keycloakProperties, keycloakId);

        try {
            restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found in Keycloak with id: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to terminate sessions for user: " + keycloakId, ex);
        }
    }



    /**
     * Creates a client role (permission) in Keycloak.
     * Permissions are non-composite client roles.
     * composite is explicitly set to false to distinguish
     * permissions from role bundles.
     */
    public void createClientRole(String clientUuid, String name, String description) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.clientRolesUrl(keycloakProperties, clientUuid);

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("description", description != null ? description : "");
        payload.put("composite", false);  // permission = non-composite by definition

        try {
            restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.Conflict ex) {
            throw new DuplicateResourceException(
                    "Permission already exists with name: " + name);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Client not found with uuid: " + clientUuid);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to create permission: " + name, ex);
        }
    }

    /**
     * Lists all client roles for a specific client.
     * Returns both permissions (non-composite) and role bundles (composite).
     * Filtering to permissions only happens in the service layer.
     */
    public List<KeycloakRoleRepresentation> listClientRoles(String clientUuid) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.clientRolesUrl(keycloakProperties, clientUuid);

        try {
            List<KeycloakRoleRepresentation> roles = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return roles == null ? List.of() : roles;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Client not found with uuid: " + clientUuid);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to list roles for client: " + clientUuid, ex);
        }
    }

    /**
     * Retrieves a single client role by name.
     */
    public KeycloakRoleRepresentation getClientRole(String clientUuid, String roleName) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.clientRoleByNameUrl(
                keycloakProperties, clientUuid, roleName);

        try {
            KeycloakRoleRepresentation role = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(KeycloakRoleRepresentation.class);

            if (role == null) {
                throw new ResourceNotFoundException(
                        "Permission not found with name: " + roleName);
            }
            return role;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Permission not found with name: " + roleName);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to fetch permission: " + roleName, ex);
        }
    }

    /**
     * Deletes a client role by name.
     * Keycloak automatically removes this role from all users
     * and composite roles that reference it.
     */
    public void deleteClientRole(String clientUuid, String roleName) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.clientRoleByNameUrl(
                keycloakProperties, clientUuid, roleName);

        try {
            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Permission not found with name: " + roleName);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to delete permission: " + roleName, ex);
        }
    }

    // Add these methods to your existing KeycloakAdminClient class
    // Reuses: listClientRoles, getClientRole, deleteClientRole (already exist)
    // New:    createBundleRole, addRoleComposites, getRoleComposites, removeRoleComposite

    /**
     * Creates a composite client role (bundle) in Keycloak.
     * composite is explicitly set to true to distinguish bundles from permissions.
     * Structure is identical to createClientRole — only the composite flag differs.
     */
    public void createBundleRole(String clientUuid, String name, String description) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.clientRolesUrl(keycloakProperties, clientUuid);

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("description", description != null ? description : "");
        // Remove: payload.put("composite", true)
        // Keycloak will set this automatically when composites are assigned

        try {
            restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.Conflict ex) {
            throw new DuplicateResourceException(
                    "Role bundle already exists with name: " + name);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Client not found with uuid: " + clientUuid);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to create role bundle: " + name, ex);
        }
    }

    /**
     * Assigns a list of permissions (non-composite roles) to a bundle.
     * Keycloak expects the full role representation objects — we resolve
     * each permission name to its representation before calling this.
     *
     * POST /admin/realms/{realm}/clients/{clientUuid}/roles/{bundleName}/composites
     */
    public void addRoleComposites(String clientUuid,
                                  String bundleName,
                                  List<KeycloakRoleRepresentation> permissions) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.roleCompositesUrl(
                keycloakProperties, clientUuid, bundleName);

        try {
            restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(permissions)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Bundle not found with name: " + bundleName);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to assign permissions to bundle: " + bundleName, ex);
        }
    }

    /**
     * Returns all roles assigned as composites of the given bundle.
     * The result includes all role types — the service layer filters
     * to non-composite (permissions) only before returning to the client.
     *
     * GET /admin/realms/{realm}/clients/{clientUuid}/roles/{bundleName}/composites
     */
    public List<KeycloakRoleRepresentation> getRoleComposites(String clientUuid,
                                                              String bundleName) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.roleCompositesUrl(
                keycloakProperties, clientUuid, bundleName);

        try {
            List<KeycloakRoleRepresentation> composites = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return composites == null ? List.of() : composites;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Bundle not found with name: " + bundleName);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to fetch composites for bundle: " + bundleName, ex);
        }
    }

    /**
     * Removes a single permission from a bundle's composites.
     * Keycloak's remove endpoint accepts a list — we wrap the single
     * role representation in a list to satisfy the API contract.
     *
     * DELETE /admin/realms/{realm}/clients/{clientUuid}/roles/{bundleName}/composites
     */
    public void removeRoleComposite(String clientUuid,
                                    String bundleName,
                                    KeycloakRoleRepresentation permission) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.roleCompositesUrl(
                keycloakProperties, clientUuid, bundleName);

        try {
            restClient.method(HttpMethod.DELETE)
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(permission))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Bundle not found with name: " + bundleName);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to remove permission from bundle: " + bundleName, ex);
        }
    }



    /**
     * Creates a group in the realm.
     * Keycloak returns 201 with Location header, no body —
     * same pattern as role creation. Caller fetches by name after.
     */
    public void createGroup(String name, String description) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupsUrl(keycloakProperties);

        Map<String, Object> payload = new HashMap<>();
        payload.put("name", name);
        payload.put("description", description != null ? description : "");

        try {
            restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.Conflict ex) {
            throw new DuplicateResourceException(
                    "Group already exists with name: " + name);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to create group: " + name, ex);
        }
    }

    /**
     * Lists all top-level groups in the realm.
     * Keycloak supports ?search=, ?first=, ?max= query params.
     * We fetch all and paginate in the service layer — consistent
     * with how listClientRoles is handled.
     */
    public List<KeycloakGroupRepresentation> listGroups() {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupsUrl(keycloakProperties);

        try {
            List<KeycloakGroupRepresentation> groups = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return groups == null ? List.of() : groups;
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to list groups", ex);
        }
    }

    /**
     * Retrieves a single group by its Keycloak-generated UUID.
     * The full representation includes realmRoles, clientRoles, and attributes.
     */
    public KeycloakGroupRepresentation getGroup(String groupId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupByIdUrl(keycloakProperties, groupId);

        try {
            KeycloakGroupRepresentation group = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(KeycloakGroupRepresentation.class);

            if (group == null) {
                throw new ResourceNotFoundException(
                        "Group not found with id: " + groupId);
            }
            return group;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Group not found with id: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to fetch group: " + groupId, ex);
        }
    }

    /**
     * Deletes a group by id.
     * Keycloak automatically removes all user memberships for this group.
     */
    public void deleteGroup(String groupId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupByIdUrl(keycloakProperties, groupId);

        try {
            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Group not found with id: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to delete group: " + groupId, ex);
        }
    }

    /**
     * Returns all role mappings assigned to a group across all clients and realm.
     * Same response structure as getUserRoleMappings — clientMappings contains
     * full KeycloakRoleRepresentation objects (id + name) per client.
     *
     * GET /admin/realms/{realm}/groups/{groupId}/role-mappings
     */
    public KeycloakUserRoleMappingRepresentation getGroupRoleMappings(String groupId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupRoleMappingsUrl(keycloakProperties, groupId);

        try {
            KeycloakUserRoleMappingRepresentation mappings = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(KeycloakUserRoleMappingRepresentation.class);
            return mappings != null ? mappings : new KeycloakUserRoleMappingRepresentation();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("Group not found with id: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to fetch role mappings for group: " + groupId, ex);
        }
    }

    /**
     * Lists role bundles (client roles) assigned to a group from a specific client.
     *
     * GET /admin/realms/{realm}/groups/{groupId}/role-mappings/clients/{clientUuid}
     */
    public List<KeycloakRoleRepresentation> listGroupClientRoles(String groupId,
                                                                 String clientUuid) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupClientRoleMappingsUrl(
                keycloakProperties, groupId, clientUuid);

        try {
            List<KeycloakRoleRepresentation> roles = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return roles == null ? List.of() : roles;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Group not found with id: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to list roles for group: " + groupId, ex);
        }
    }

    /**
     * Assigns client roles (role bundles) to a group.
     * Keycloak expects the full role representation objects.
     *
     * POST /admin/realms/{realm}/groups/{groupId}/role-mappings/clients/{clientUuid}
     */
    public void addGroupClientRoles(String groupId,
                                    String clientUuid,
                                    List<KeycloakRoleRepresentation> roles) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupClientRoleMappingsUrl(
                keycloakProperties, groupId, clientUuid);

        try {
            restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(roles)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Group not found with id: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to assign roles to group: " + groupId, ex);
        }
    }

    /**
     * Removes a single client role (role bundle) from a group.
     * Keycloak DELETE expects a list — we wrap the single role.
     *
     * DELETE /admin/realms/{realm}/groups/{groupId}/role-mappings/clients/{clientUuid}
     */
    public void removeGroupClientRole(String groupId,
                                      String clientUuid,
                                      KeycloakRoleRepresentation role) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupClientRoleMappingsUrl(
                keycloakProperties, groupId, clientUuid);

        try {
            restClient.method(HttpMethod.DELETE)
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(role))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Group not found with id: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to remove role from group: " + groupId, ex);
        }
    }

    /**
     * Lists members (users) of a group with Keycloak-side pagination.
     * Returns lightweight user representations — id, username, email, name.
     *
     * GET /admin/realms/{realm}/groups/{groupId}/members?first={offset}&max={limit}
     */
    public List<KeycloakUserRepresentation> listGroupMembers(String groupId,
                                                             int first,
                                                             int max) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.groupMembersUrl(keycloakProperties, groupId)
                + "?first=" + first + "&max=" + max;

        try {
            List<KeycloakUserRepresentation> members = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return members == null ? List.of() : members;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "Group not found with id: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to list members of group: " + groupId, ex);
        }
    }

    /**
     * Adds a user to a group.
     * Membership is managed from the user side in Keycloak.
     *
     * PUT /admin/realms/{realm}/users/{keycloakId}/groups/{groupId}
     */
    public void addUserToGroup(String keycloakId, String groupId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userGroupMembershipUrl(
                keycloakProperties, keycloakId, groupId);

        try {
            restClient.put()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User or group not found. keycloakId: " + keycloakId
                            + ", groupId: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to add user " + keycloakId + " to group: " + groupId, ex);
        }
    }

    /**
     * Removes a user from a group.
     *
     * DELETE /admin/realms/{realm}/users/{keycloakId}/groups/{groupId}
     */
    public void removeUserFromGroup(String keycloakId, String groupId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userGroupMembershipUrl(
                keycloakProperties, keycloakId, groupId);

        try {
            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User or group not found. keycloakId: " + keycloakId
                            + ", groupId: " + groupId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to remove user " + keycloakId + " from group: " + groupId, ex);
        }
    }


    /**
     * Returns the full role mappings for a user — direct client role assignments
     * plus realm roles. Group-inherited roles are NOT included here; they come
     * from the groups endpoint.
     *
     * GET /admin/realms/{realm}/users/{keycloakId}/role-mappings
     */
    public KeycloakUserRoleMappingRepresentation getUserRoleMappings(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userRoleMappingsUrl(keycloakProperties, keycloakId);

        try {
            KeycloakUserRoleMappingRepresentation mappings = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(KeycloakUserRoleMappingRepresentation.class);

            if (mappings == null) {
                throw new ResourceNotFoundException(
                        "User not found with keycloakId: " + keycloakId);
            }
            return mappings;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found with keycloakId: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to fetch role mappings for user: " + keycloakId, ex);
        }
    }

    /**
     * Returns direct client role assignments for a user from a specific client.
     * Does NOT include group-inherited roles.
     *
     * GET /admin/realms/{realm}/users/{keycloakId}/role-mappings/clients/{clientUuid}
     */
    public List<KeycloakRoleRepresentation> getUserClientRoles(String keycloakId,
                                                               String clientUuid) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userClientRoleMappingsUrl(
                keycloakProperties, keycloakId, clientUuid);

        try {
            List<KeycloakRoleRepresentation> roles = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return roles == null ? List.of() : roles;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found with keycloakId: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to fetch client roles for user: " + keycloakId, ex);
        }
    }

    /**
     * Directly assigns client roles (role bundles) to a user.
     * Keycloak requires the full role representation objects.
     *
     * POST /admin/realms/{realm}/users/{keycloakId}/role-mappings/clients/{clientUuid}
     */
    public void assignClientRolesToUser(String keycloakId,
                                        String clientUuid,
                                        List<KeycloakRoleRepresentation> roles) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userClientRoleMappingsUrl(
                keycloakProperties, keycloakId, clientUuid);

        try {
            restClient.post()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(roles)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found with keycloakId: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to assign roles to user: " + keycloakId, ex);
        }
    }

    /**
     * Removes a direct client role assignment from a user.
     * Keycloak DELETE expects a list — we wrap the single role.
     * Only removes the direct assignment; group-inherited roles are unaffected.
     *
     * DELETE /admin/realms/{realm}/users/{keycloakId}/role-mappings/clients/{clientUuid}
     */
    public void removeClientRoleFromUser(String keycloakId,
                                         String clientUuid,
                                         KeycloakRoleRepresentation role) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userClientRoleMappingsUrl(
                keycloakProperties, keycloakId, clientUuid);

        try {
            restClient.method(HttpMethod.DELETE)
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(role))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found with keycloakId: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to remove role from user: " + keycloakId, ex);
        }
    }

    /**
     * Returns all groups a user belongs to.
     * Used to resolve group-inherited roles for the full role listing.
     *
     * GET /admin/realms/{realm}/users/{keycloakId}/groups
     */
    public List<KeycloakGroupRepresentation> getUserGroups(String keycloakId) {
        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.userGroupsUrl(keycloakProperties, keycloakId);

        try {
            List<KeycloakGroupRepresentation> groups = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return groups == null ? List.of() : groups;
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException(
                    "User not found with keycloakId: " + keycloakId);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to fetch groups for user: " + keycloakId, ex);
        }
    }


    /**
     * Registers a client in Keycloak and returns the assigned UUID.
     *  Keycloak returns 201 with a Location header; the UUID is extracted from that header.
     *
     * POST /admin/realms/{realm}/clients
     */
     public String createClient(KeycloakClientRepresentation representation) {
         String accessToken = getAdminAccessToken();
         String url = KeycloakEndpoints.adminClientsUrl(keycloakProperties);

         try {
             var response = restClient.post()
                     .uri(url)
                     .header("Authorization", "Bearer " + accessToken)
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(representation)
                     .retrieve()
                     .toBodilessEntity();

             if (response.getHeaders().getLocation() == null) {
                 throw new KeycloakSyncException("Keycloak returned no Location header after client creation");
             }

             // Location: .../clients/{uuid}
             String location = response.getHeaders().getLocation().toString();
             return location.substring(location.lastIndexOf('/') + 1);
         } catch (RestClientException e) {
             throw new KeycloakSyncException(
                     "Failed to create client in Keycloak: ",  e);
         }
     }


    /**
     * Returns all clients from Keycloak with server-side offset pagination.
     *
     * @param first zero-based offset
     * @param max   page size
     *
     * GET /admin/realms/{realm}/clients?first={offset}&max={limit}
     */
    public List<KeycloakClientRepresentation> listClients(int first, int max) {

        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminClientsUrl(keycloakProperties);

        try {

            List<KeycloakClientRepresentation> clients = restClient.get()
                    .uri(url + "?first=" + first + "&max=" + max)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            return clients == null ? List.of() : clients;

        } catch (RestClientException ex) {
            throw new KeycloakSyncException(
                    "Failed to list clients from Keycloak", ex);
        }
    }

    /**
     * Returns the total number of clients in Keycloak.
     * GET /admin/realms/{realm}/clients/count
     *
     * @return
     */
    public int countClients(String search) {

//        String accessToken = getAdminAccessToken();
//        String url = KeycloakEndpoints.adminClientsCountUrl(keycloakProperties);
//
//        try {
//
//            Long count = restClient.get()
//                    .uri(url)
//                    .header("Authorization", "Bearer " + accessToken)
//                    .retrieve()
//                    .body(Long.class);
//
//            return count == null ? 0L : count;
//
//        } catch (RestClientException ex) {
//
//            throw new KeycloakSyncException(
//                    "Failed to count clients from Keycloak", ex);
//        }

        // Keycloak has no count endpoint for clients.
        // Caller should use last=true/false for navigation instead of totalElements.
        return -1;
    }


    /**
     * Returns a single client by its internal Keycloak UUID.
     * GET /admin/realms/{realm}/clients/{clientUuid}
     *
     * @param clientUuid internal Keycloak client UUID
     * @return matching client representation
     */
    public KeycloakClientRepresentation getClientById(String clientUuid) {

        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminClientByUuidUrl(
                keycloakProperties,
                clientUuid
        );

        try {

            KeycloakClientRepresentation client = restClient.get()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(KeycloakClientRepresentation.class);

            if (client == null) {
                throw new ResourceNotFoundException(
                        "Client not found with uuid: " + clientUuid);
            }

            return client;

        } catch (HttpClientErrorException.NotFound ex) {

            throw new ResourceNotFoundException(
                    "Client not found with uuid: " + clientUuid);

        } catch (RestClientException ex) {

            throw new KeycloakSyncException(
                    "Failed to retrieve client from Keycloak: " + clientUuid,
                    ex
            );
        }
    }


    /**
     * Deletes a client from Keycloak using its internal UUID.
     * DELETE /admin/realms/{realm}/clients/{clientUuid}
     *
     * @param clientUuid internal Keycloak client UUID
     */
    public void deleteClient(String clientUuid) {

        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminClientByUuidUrl(
                keycloakProperties,
                clientUuid
        );

        try {

            restClient.delete()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .toBodilessEntity();

        } catch (HttpClientErrorException.NotFound ex) {

            throw new ResourceNotFoundException(
                    "Client not found with uuid: " + clientUuid);

        } catch (RestClientException ex) {

            throw new KeycloakSyncException(
                    "Failed to delete client from Keycloak: " + clientUuid,
                    ex
            );
        }
    }


    /**
     * Updates the enabled status of a Keycloak client.
     * PUT /admin/realms/{realm}/clients/{clientUuid}
     *
     * Keycloak requires full client representation for update operations,
     * so the existing client is first fetched and then updated.
     *
     * @param clientUuid internal Keycloak client UUID
     * @param enabled desired enabled status
     */
    public void setClientEnabled(String clientUuid,
                                 boolean enabled) {

        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminClientByUuidUrl(
                keycloakProperties,
                clientUuid
        );

        try {

            KeycloakClientRepresentation client =
                    getClientById(clientUuid);

            client.setEnabled(enabled);

            restClient.put()
                    .uri(url)
                    .header("Authorization", "Bearer " + accessToken)
                    .body(client)
                    .retrieve()
                    .toBodilessEntity();

        } catch (HttpClientErrorException.NotFound ex) {

            throw new ResourceNotFoundException(
                    "Client not found with uuid: " + clientUuid);

        } catch (RestClientException ex) {

            throw new KeycloakSyncException(
                    "Failed to update enabled status for client: "
                            + clientUuid,
                    ex
            );
        }
    }


    /**
     * Checks whether a client already exists by clientId.
     * GET /admin/realms/{realm}/clients?clientId={clientId}
     *
     * @param clientId human-facing client identifier
     * @return true if client already exists
     */
    public boolean clientIdExists(String clientId) {

        String accessToken = getAdminAccessToken();
        String url = KeycloakEndpoints.adminClientsUrl(
                keycloakProperties
        );

        try {

            List<KeycloakClientRepresentation> clients =
                    restClient.get()
                            .uri(url + "?clientId=" + clientId)
                            .header("Authorization",
                                    "Bearer " + accessToken)
                            .retrieve()
                            .body(new ParameterizedTypeReference<>() {});

            return clients != null && !clients.isEmpty();

        } catch (RestClientException ex) {

            throw new KeycloakSyncException(
                    "Failed to check existing clientId: " + clientId,
                    ex
            );
        }
    }

}
