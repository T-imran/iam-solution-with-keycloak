package com.era.ums.modules.sessions.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakSessionRepresentation;
import com.era.ums.modules.sessions.dto.SessionResponse;
import com.era.ums.shared.exception.ResourceNotFoundException;
import com.era.ums.shared.response.PagedResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SessionService")
class SessionServiceTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @InjectMocks
    private SessionService sessionService;

    private static final String CLIENT_UUID = "client-internal-uuid-123";

    private KeycloakSessionRepresentation session(String id,
                                                  String userId,
                                                  String username) {
        KeycloakSessionRepresentation s = new KeycloakSessionRepresentation();
        s.setId(id);
        s.setUserId(userId);
        s.setUsername(username);
        s.setIpAddress("192.168.1.1");
        s.setStart(System.currentTimeMillis() - 60_000L);
        s.setLastAccess(System.currentTimeMillis());
        return s;
    }

    // ---------------------------------------------------------------
    // listClientSessions
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should return sessions for a specific client")
    void shouldReturnSessionsForClient() {
        when(keycloakSyncService.listClientSessions(CLIENT_UUID, 0, 20))
                .thenReturn(List.of(
                        session("s1", "user-uuid-1", "ahmed"),
                        session("s2", "user-uuid-2", "karim")
                ));

        PagedResponse<SessionResponse> result =
                sessionService.listClientSessions(CLIENT_UUID, 0, 20);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();
    }

    @Test
    @DisplayName("should return empty response when clientUuid is null")
    void shouldReturnEmptyWhenClientUuidIsNull() {
        PagedResponse<SessionResponse> result =
                sessionService.listClientSessions(null, 0, 20);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
        verifyNoInteractions(keycloakSyncService);
    }

    @Test
    @DisplayName("should return empty response when clientUuid is blank")
    void shouldReturnEmptyWhenClientUuidIsBlank() {
        PagedResponse<SessionResponse> result =
                sessionService.listClientSessions("   ", 0, 20);

        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(keycloakSyncService);
    }

    @Test
    @DisplayName("should throw ResourceNotFoundException for unknown client")
    void shouldThrowForUnknownClient() {
        when(keycloakSyncService.listClientSessions(CLIENT_UUID, 0, 20))
                .thenThrow(new ResourceNotFoundException(
                        "Client not found in Keycloak with uuid: " + CLIENT_UUID));

        assertThatThrownBy(() ->
                sessionService.listClientSessions(CLIENT_UUID, 0, 20))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(CLIENT_UUID);
    }

    @Test
    @DisplayName("should calculate pagination correctly across multiple pages")
    void shouldCalculatePaginationCorrectly() {
        when(keycloakSyncService.listClientSessions(CLIENT_UUID, 0, 5))
                .thenReturn(List.of(
                        session("s1", "u1", "user1"),
                        session("s2", "u2", "user2"),
                        session("s3", "u3", "user3"),
                        session("s4", "u4", "user4"),
                        session("s5", "u5", "user5")
                ));

        PagedResponse<SessionResponse> result =
                sessionService.listClientSessions(CLIENT_UUID, 0, 5);

        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();
    }

    // ---------------------------------------------------------------
    // listUserSessions
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should return paged sessions for a specific user")
    void shouldReturnUserSessions() {
        String keycloakId = "user-uuid-1";
        when(keycloakSyncService.listUserSessions(keycloakId)).thenReturn(List.of(
                session("s1", keycloakId, "ahmed"),
                session("s2", keycloakId, "ahmed")
        ));

        PagedResponse<SessionResponse> result = sessionService.listUserSessions(keycloakId, 0, 20);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getTotalPages()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();
        assertThat(result.getContent()).allMatch(s -> s.getUserId().equals(keycloakId));
    }

    @Test
    @DisplayName("should throw ResourceNotFoundException for unknown user")
    void shouldThrowForUnknownUser() {
        String keycloakId = "unknown-uuid";
        when(keycloakSyncService.listUserSessions(keycloakId))
                .thenThrow(new ResourceNotFoundException(
                        "User not found in Keycloak with id: " + keycloakId));

        assertThatThrownBy(() -> sessionService.listUserSessions(keycloakId, 0, 20))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(keycloakId);
    }

    @Test
    @DisplayName("should apply page and size for user sessions")
    void shouldApplyPaginationForUserSessions() {
        String keycloakId = "user-uuid-1";
        when(keycloakSyncService.listUserSessions(keycloakId)).thenReturn(List.of(
                session("s1", keycloakId, "ahmed"),
                session("s2", keycloakId, "ahmed"),
                session("s3", keycloakId, "ahmed")
        ));

        PagedResponse<SessionResponse> result = sessionService.listUserSessions(keycloakId, 1, 2);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.isLast()).isTrue();
        assertThat(result.getContent().getFirst().getSessionId()).isEqualTo("s3");
    }

    // ---------------------------------------------------------------
    // terminateSession
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should terminate a single session successfully")
    void shouldTerminateSingleSession() {
        doNothing().when(keycloakSyncService).terminateSession("session-uuid-1");

        sessionService.terminateSession("session-uuid-1");

        verify(keycloakSyncService, times(1)).terminateSession("session-uuid-1");
    }

    @Test
    @DisplayName("should throw ResourceNotFoundException for unknown session")
    void shouldThrowForUnknownSession() {
        doThrow(new ResourceNotFoundException("Session not found with id: unknown"))
                .when(keycloakSyncService).terminateSession("unknown");

        assertThatThrownBy(() -> sessionService.terminateSession("unknown"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------------------------------------------------------------
    // terminateAllUserSessions
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should terminate all sessions for a user")
    void shouldTerminateAllUserSessions() {
        doNothing().when(keycloakSyncService).terminateAllUserSessions("user-uuid-1");

        sessionService.terminateAllUserSessions("user-uuid-1");

        verify(keycloakSyncService, times(1)).terminateAllUserSessions("user-uuid-1");
    }

    // ---------------------------------------------------------------
    // Response mapping
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should correctly map session fields to SessionResponse")
    void shouldMapSessionFieldsCorrectly() {
        long startMillis = System.currentTimeMillis() - 120_000L;
        KeycloakSessionRepresentation raw = new KeycloakSessionRepresentation();
        raw.setId("s1");
        raw.setUserId("user-uuid-1");
        raw.setUsername("ahmed");
        raw.setIpAddress("10.0.0.1");
        raw.setStart(startMillis);
        raw.setLastAccess(System.currentTimeMillis());

        when(keycloakSyncService.listUserSessions("user-uuid-1"))
                .thenReturn(List.of(raw));

        PagedResponse<SessionResponse> result =
                sessionService.listUserSessions("user-uuid-1", 0, 20);

        SessionResponse response = result.getContent().getFirst();
        assertThat(response.getSessionId()).isEqualTo("s1");
        assertThat(response.getUserId()).isEqualTo("user-uuid-1");
        assertThat(response.getUsername()).isEqualTo("ahmed");
        assertThat(response.getIpAddress()).isEqualTo("10.0.0.1");
        assertThat(response.getDurationSeconds()).isGreaterThanOrEqualTo(120L);
    }

}