package com.era.ums.infrastructure.keycloak;

import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.shared.exception.InvalidCredentialsException;
import com.era.ums.shared.exception.KeycloakSyncException;
import com.era.ums.shared.exception.TemporaryPasswordRequiredException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

@Component
public class KeycloakAuthClient {

    private final KeycloakProperties keycloakProperties;
    private final RestClient restClient;

    public KeycloakAuthClient(KeycloakProperties keycloakProperties) {
        this.keycloakProperties = keycloakProperties;
        this.restClient = RestClient.create();
    }

    public TokenResponse login(String username, String password) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", keycloakProperties.getAdmin().getClientId());
        form.add("client_secret", keycloakProperties.getAdmin().getClientSecret());
        form.add("scope", keycloakProperties.getScope());
        form.add("username", username);
        form.add("password", password);

        return exchangeToken(form, KeycloakEndpoints.tokenUrl(keycloakProperties));
    }

    public TokenResponse refresh(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("client_id", keycloakProperties.getAdmin().getClientId());
        form.add("client_secret", keycloakProperties.getAdmin().getClientSecret());
        form.add("scope", keycloakProperties.getScope());
        form.add("refresh_token", refreshToken);

        return exchangeToken(form, KeycloakEndpoints.tokenUrl(keycloakProperties));
    }

    public void logout(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", keycloakProperties.getAdmin().getClientId());
        form.add("client_secret", keycloakProperties.getAdmin().getClientSecret());
        form.add("refresh_token", refreshToken);

        try {
            restClient.post()
                    .uri(KeycloakEndpoints.logoutUrl(keycloakProperties))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to logout from Keycloak", ex);
        }
    }

    /**
     * Verifies the user's current password by doing a direct password grant against
     * Keycloak's token endpoint. The issued token is discarded — we only care whether
     * the credentials are accepted. This is intentionally separate from the AuthService
     * login flow (no temporary-password / OTP / disabled-account diagnostics): it is a
     * pure credential check used before a self-service password change.
     */
    public void verifyCurrentPassword(String username, String currentPassword) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", keycloakProperties.getAdmin().getClientId());
        form.add("client_secret", keycloakProperties.getAdmin().getClientSecret());
        form.add("scope", keycloakProperties.getScope());
        form.add("username", username);
        form.add("password", currentPassword);

        try {
            restClient.post()
                    .uri(KeycloakEndpoints.tokenUrl(keycloakProperties))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.Unauthorized ex) {
            // invalid_grant => the supplied current password does not match.
            throw new InvalidCredentialsException("Current password is incorrect", ex);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to verify current password in Keycloak", ex);
        }
    }

    public boolean verifyTemporaryPassword(String username, String password) {
        try {
            login(username, password);
            // Login fully succeeded — password is valid (temp flag was already cleared)
            return true;
        } catch (TemporaryPasswordRequiredException ex) {
            // "Account is not fully set up" — password is correct and still temporary
            return true;
        } catch (InvalidCredentialsException ex) {
            // Wrong password
            return false;
        }
    }

    private TokenResponse exchangeToken(MultiValueMap<String, String> form, String tokenUrl) {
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

            return TokenResponse.builder()
                    .accessToken(response.get("access_token").toString())
                    .refreshToken(response.get("refresh_token") != null ? response.get("refresh_token").toString() : null)
                    .idToken(response.get("id_token") != null ? response.get("id_token").toString() : null)
                    .tokenType(response.get("token_type") != null ? response.get("token_type").toString() : null)
                    .scope(response.get("scope") != null ? response.get("scope").toString() : null)
                    .expiresIn(toInteger(response.get("expires_in")))
                    .refreshExpiresIn(toInteger(response.get("refresh_expires_in")))
                    .refreshTokenExpiresIn(toInteger(response.get("refresh_token_expires_in")))
                    .build();
        } catch (HttpClientErrorException.BadRequest ex) {
            if (isTemporaryPasswordRequired(ex)) {
                throw new TemporaryPasswordRequiredException("Temporary password must be changed before login", ex);
            }
            if (isInvalidCredentials(ex)) {
                throw new InvalidCredentialsException("Invalid user credentials", ex);
            }

            throw new KeycloakSyncException("Failed to request token from Keycloak", ex);
        } catch (RestClientException ex) {
            throw new KeycloakSyncException("Failed to request token from Keycloak", ex);
        }
    }

    private boolean isTemporaryPasswordRequired(HttpClientErrorException.BadRequest ex) {
        String responseBody = ex.getResponseBodyAsString();
        if (responseBody == null) {
            return false;
        }

        return responseBody.contains("\"error\":\"invalid_grant\"")
                && responseBody.contains("\"error_description\":\"Account is not fully set up\"");
    }

    private boolean isInvalidCredentials(HttpClientErrorException.BadRequest ex) {
        String responseBody = ex.getResponseBodyAsString();
        if (responseBody == null) {
            return false;
        }
        // Match any invalid_grant that isn't the temporary-password case (already checked above).
        // "Account disabled", "Account temporarily disabled", "Invalid user credentials", etc.
        // all flow back to AuthService so UserLoginValidationService can diagnose the real reason.
        return responseBody.contains("\"error\":\"invalid_grant\"");
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
