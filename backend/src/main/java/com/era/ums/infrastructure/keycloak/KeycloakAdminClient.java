package com.era.ums.infrastructure.keycloak;

import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.shared.exception.KeycloakSyncException;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class KeycloakAdminClient {

    private final KeycloakProperties keycloakProperties;
    private final RestClient restClient;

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
        payload.put("enabled", true);
        payload.put("credentials", List.of(Map.of(
                "type", "password",
                "value", request.getPassword(),
                "temporary", Boolean.TRUE.equals(request.getForceChangePassword())
        )));

        if (request.getMobileNumber() != null && !request.getMobileNumber().isBlank()) {
            payload.put("attributes", Map.of("mobileNumber", List.of(request.getMobileNumber())));
        }

        if (Boolean.TRUE.equals(request.getForceChangePassword())) {
            payload.put("requiredActions", List.of("UPDATE_PASSWORD"));
        }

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

    private String getAdminAccessToken() {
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
                    .body(new ParameterizedTypeReference<>() {
                    });

            if (response == null || response.get("access_token") == null) {
                throw new KeycloakSyncException("Keycloak token response did not include access_token");
            }

            return response.get("access_token").toString();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to get Keycloak admin token", ex);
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
}
