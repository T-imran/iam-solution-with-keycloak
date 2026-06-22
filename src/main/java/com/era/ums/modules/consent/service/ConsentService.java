package com.era.ums.modules.consent.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakConsentRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.consent.dto.ClientConsentResponse;
import com.era.ums.modules.consent.dto.ConsentResponse;
import com.era.ums.modules.consent.dto.UserConsentsResponse;
import com.era.ums.shared.auth.RoleValidator;
import com.era.ums.shared.response.PagedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ConsentService {

    private final KeycloakSyncService keycloakSyncService;
    private final RoleValidator roleValidator;

    public ConsentService(KeycloakSyncService keycloakSyncService, RoleValidator roleValidator) {
        this.keycloakSyncService = keycloakSyncService;
        this.roleValidator = roleValidator;
    }

    /**
     * API 1 — All users with their consents across all clients.
     * Optional username search (case-insensitive contains) and clientId filter.
     * When clientId is given, only users holding a consent for that client are returned.
     */
    public PagedResponse<UserConsentsResponse> getAllUserConsents(String username,
                                                                  String clientId,
                                                                  int page,
                                                                  int size) {
        roleValidator.requireAdminAccess();

        Map<String, String> clientNames = clientNameMap();
        List<KeycloakUserRepresentation> users = keycloakSyncService.listAllUsers();

        List<UserConsentsResponse> result = users.stream()
                .filter(user -> matchesUsername(user, username))
                .map(user -> {
                    List<ConsentResponse> consents = keycloakSyncService.getUserConsents(user.getId()).stream()
                            .filter(consent -> clientId == null || clientId.isBlank()
                                    || clientId.equals(consent.getClientId()))
                            .map(consent -> toConsentResponse(consent, clientNames))
                            .toList();
                    return UserConsentsResponse.builder()
                            .userId(user.getId())
                            .username(user.getUsername())
                            .email(user.getEmail())
                            .consents(consents)
                            .build();
                })
                // when filtering by clientId, drop users with no matching consent
                .filter(uc -> clientId == null || clientId.isBlank() || !uc.getConsents().isEmpty())
                .toList();

        return paginate(result, page, size);
    }

    /**
     * API 2 — All consents granted by a specific user.
     */
    public PagedResponse<ConsentResponse> getUserConsents(String userId, int page, int size) {
        roleValidator.requireAdminAccess();

        Map<String, String> clientNames = clientNameMap();
        List<ConsentResponse> consents = keycloakSyncService.getUserConsents(userId).stream()
                .map(consent -> toConsentResponse(consent, clientNames))
                .toList();

        return paginate(consents, page, size);
    }

    /**
     * API 3 — All users who consented to a specific client.
     */
    public PagedResponse<ClientConsentResponse> getClientConsents(String clientId, int page, int size) {
        roleValidator.requireAdminAccess();

        List<KeycloakUserRepresentation> users = keycloakSyncService.listAllUsers();

        List<ClientConsentResponse> result = users.stream()
                .map(user -> {
                    Optional<KeycloakConsentRepresentation> match = keycloakSyncService
                            .getUserConsents(user.getId()).stream()
                            .filter(consent -> clientId.equals(consent.getClientId()))
                            .findFirst();
                    return match.map(consent -> ClientConsentResponse.builder()
                            .userId(user.getId())
                            .username(user.getUsername())
                            .email(user.getEmail())
                            .grantedScopes(consent.getGrantedClientScopes())
                            .createdDate(formatTimestamp(consent.getCreatedDate()))
                            .build()).orElse(null);
                })
                .filter(Objects::nonNull)
                .toList();

        return paginate(result, page, size);
    }

    /**
     * API 4 — Revoke a specific user's consent for a specific client.
     */
    public void revokeUserConsent(String userId, String clientId) {
        roleValidator.requireAdminAccess();
        keycloakSyncService.revokeUserConsent(userId, clientId);
        log.info("Revoked consent for user: {} and client: {}", userId, clientId);
    }

    /**
     * API 5 — Revoke ALL users' consents for a specific client.
     * Only users actually holding a consent for the client are touched,
     * which avoids 404s from Keycloak for users without that consent.
     * Returns the number of consents revoked.
     */
    public int revokeAllConsentsForClient(String clientId) {
        roleValidator.requireAdminAccess();

        List<KeycloakUserRepresentation> users = keycloakSyncService.listAllUsers();
        int revoked = 0;

        for (KeycloakUserRepresentation user : users) {
            boolean hasConsent = keycloakSyncService.getUserConsents(user.getId()).stream()
                    .anyMatch(consent -> clientId.equals(consent.getClientId()));
            if (hasConsent) {
                keycloakSyncService.revokeUserConsent(user.getId(), clientId);
                revoked++;
            }
        }

        log.info("Revoked consent for client: {} across {} users", clientId, revoked);
        return revoked;
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private boolean matchesUsername(KeycloakUserRepresentation user, String username) {
        if (username == null || username.isBlank()) {
            return true;
        }
        return user.getUsername() != null
                && user.getUsername().toLowerCase().contains(username.toLowerCase());
    }

    /**
     * Builds a clientId → display-name lookup in a single call.
     * Falls back to the clientId when no friendly name is set.
     */
    private Map<String, String> clientNameMap() {
        return keycloakSyncService.listClients().stream()
                .filter(client -> client.getClientId() != null)
                .collect(Collectors.toMap(
                        KeycloakClientRepresentation::getClientId,
                        client -> (client.getName() != null && !client.getName().isBlank())
                                ? client.getName()
                                : client.getClientId(),
                        (existing, duplicate) -> existing));
    }

    private ConsentResponse toConsentResponse(KeycloakConsentRepresentation consent,
                                              Map<String, String> clientNames) {
        return ConsentResponse.builder()
                .clientId(consent.getClientId())
                .clientName(clientNames.getOrDefault(consent.getClientId(), consent.getClientId()))
                .grantedScopes(consent.getGrantedClientScopes())
                .createdDate(formatTimestamp(consent.getCreatedDate()))
                .lastUpdatedDate(formatTimestamp(consent.getLastUpdatedDate()))
                .build();
    }

    private <T> PagedResponse<T> paginate(List<T> all, int page, int size) {
        int totalElements = all.size();
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;

        return PagedResponse.<T>builder()
                .content(all.subList(fromIndex, toIndex))
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(toIndex >= totalElements)
                .build();
    }

    private String formatTimestamp(Long millis) {
        if (millis == null || millis == 0) {
            return null;
        }
        return Instant.ofEpochMilli(millis).toString();
    }
}
