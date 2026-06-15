package com.era.ums.modules.sessions.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakSessionRepresentation;
import com.era.ums.modules.sessions.dto.SessionResponse;
import com.era.ums.shared.exception.AccessDeniedException;
import com.era.ums.shared.response.PagedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@Slf4j
public class SessionService {

    private final KeycloakSyncService keycloakSyncService;

    public SessionService(KeycloakSyncService keycloakSyncService) {
        this.keycloakSyncService = keycloakSyncService;
    }

    /**
     * Lists active sessions for a specific client with real pagination.
     *
     * Why client-based instead of realm-wide:
     * Keycloak's client sessions endpoint supports native pagination
     * and a count endpoint — so totalElements and totalPages are accurate.
     * Realm-wide sessions had no reliable count endpoint.
     *
     * clientUuid: the internal Keycloak UUID of the client (not clientId string).
     * The frontend gets this UUID from the client list page and passes it here.
     * When clientUuid is null, returns empty — caller must select a client first.
     */
    public PagedResponse<SessionResponse> listClientSessions(String clientUuid,
                                                             int page,
                                                             int size) {
        if (clientUuid == null || clientUuid.isBlank()) {
            return PagedResponse.<SessionResponse>builder()
                    .content(List.of())
                    .page(page)
                    .size(size)
                    .totalElements(0)
                    .totalPages(0)
                    .last(true)
                    .build();
        }

        // Fetch all actual sessions from Keycloak
        List<SessionResponse> allSessions = keycloakSyncService
                .listClientSessions(clientUuid, page, size)
                .stream()
                .map(this::toResponse)
                .toList();

        int totalElements = allSessions.size();

        // Safe pagination calculation
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);

        List<SessionResponse> content =
                allSessions.subList(fromIndex, toIndex);

        int totalPages = size > 0
                ? (int) Math.ceil((double) totalElements / size)
                : 0;

        boolean isLast = toIndex >= totalElements;

        log.info(
                "Listed {} sessions for clientUuid={} (page={}, size={})",
                content.size(),
                clientUuid,
                page,
                size
        );

        return PagedResponse.<SessionResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(isLast)
                .build();

    }

    /**
     * Lists all active sessions for a specific user.
     * Used from the user list page → three-dot → view sessions.
     * No pagination needed — a single user rarely has many active sessions.
     */
    public PagedResponse<SessionResponse> listUserSessions(
            String userId,
            int page,
            int size
    ) {

        List<SessionResponse> allSessions = keycloakSyncService
                .listUserSessions(userId)
                .stream()
                .map(this::toResponse)
                .toList();

        int totalElements = allSessions.size();

        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);

        List<SessionResponse> content =
                allSessions.subList(fromIndex, toIndex);

        int totalPages = size > 0
                ? (int) Math.ceil((double) totalElements / size)
                : 0;

        boolean isLast = toIndex >= totalElements;

        return PagedResponse.<SessionResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(isLast)
                .build();
    }

    /**
     * Terminates a single session immediately.
     * Keycloak invalidates the token — user must re-authenticate.
     */
    public void terminateSession(String sessionId) {
        keycloakSyncService.terminateSession(sessionId);
    }

    /**
     * Terminates a session only if it belongs to the requesting user.
     * Fetches the user's own sessions first and verifies ownership before
     * delegating to Keycloak — prevents a user from terminating someone else's session.
     */
    public void terminateOwnSession(String userId, String sessionId) {
        boolean owned = keycloakSyncService.listUserSessions(userId)
                .stream()
                .anyMatch(s -> sessionId.equals(s.getId()));

        if (!owned) {
            throw new AccessDeniedException("Session not found or does not belong to the current user");
        }

        keycloakSyncService.terminateSession(sessionId);
    }

    /**
     * Terminates all active sessions for a user.
     * Equivalent to forced logout across all devices.
     */
    public void terminateAllUserSessions(String userId) {
        keycloakSyncService.terminateAllUserSessions(userId);
    }

    // ---------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------


    private SessionResponse toResponse(KeycloakSessionRepresentation session) {
        Instant startedAt = session.getStart() != null
                ? Instant.ofEpochMilli(session.getStart())
                : null;

        Instant lastAccessAt = session.getLastAccess() != null
                ? Instant.ofEpochMilli(session.getLastAccess())
                : null;

        Long durationSeconds = startedAt != null
                ? Instant.now().getEpochSecond() - startedAt.getEpochSecond()
                : null;

        return SessionResponse.builder()
                .sessionId(session.getId())
                .userId(session.getUserId())
                .username(session.getUsername())
                .ipAddress(session.getIpAddress())
                .startedAt(startedAt)
                .lastAccessAt(lastAccessAt)
                .durationSeconds(durationSeconds)
                .build();
    }
}
