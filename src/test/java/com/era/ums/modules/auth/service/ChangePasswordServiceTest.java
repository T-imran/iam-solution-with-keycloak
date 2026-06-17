package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakSessionRepresentation;
import com.era.ums.modules.auth.dto.ChangePasswordRequest;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.exception.InvalidCredentialsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ChangePasswordService")
class ChangePasswordServiceTest {

    @Mock
    private KeycloakAuthClient keycloakAuthClient;

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @Mock
    private AuthAuditService authAuditService;

    @InjectMocks
    private ChangePasswordService changePasswordService;

    private static final String KEYCLOAK_ID = "kc-1";
    private static final String USERNAME = "alice";
    private static final String CURRENT_SESSION = "sess-current";

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private ChangePasswordRequest request(String current, String next, String confirm) {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword(current);
        request.setNewPassword(next);
        request.setConfirmPassword(confirm);
        return request;
    }

    private KeycloakSessionRepresentation session(String id) {
        KeycloakSessionRepresentation s = new KeycloakSessionRepresentation();
        s.setId(id);
        return s;
    }

    // -----------------------------------------------------------------------
    // Happy path
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("changePassword() — success")
    class Success {

        @Test
        @DisplayName("should verify current password, reset it, audit, and terminate only other sessions — in order")
        void shouldChangePasswordAndTerminateOtherSessions() {
            when(keycloakSyncService.listUserSessions(KEYCLOAK_ID))
                    .thenReturn(List.of(session(CURRENT_SESSION), session("sess-other")));

            changePasswordService.changePassword(
                    KEYCLOAK_ID, USERNAME, CURRENT_SESSION, request("OldPass123", "NewPass123", "NewPass123"));

            InOrder order = inOrder(keycloakAuthClient, keycloakSyncService, authAuditService);
            order.verify(keycloakAuthClient).verifyCurrentPassword(USERNAME, "OldPass123");
            order.verify(keycloakSyncService).resetUserPassword(KEYCLOAK_ID, "NewPass123", false);
            order.verify(authAuditService).record(AuthEventType.PASSWORD_CHANGED, USERNAME, KEYCLOAK_ID, null);
            order.verify(keycloakSyncService).listUserSessions(KEYCLOAK_ID);
            order.verify(keycloakSyncService).terminateSession("sess-other");

            // The current session must NOT be terminated.
            verify(keycloakSyncService, never()).terminateSession(CURRENT_SESSION);
        }

        @Test
        @DisplayName("should not terminate any session when only the current session exists")
        void shouldNotTerminateWhenOnlyCurrentSession() {
            when(keycloakSyncService.listUserSessions(KEYCLOAK_ID))
                    .thenReturn(List.of(session(CURRENT_SESSION)));

            changePasswordService.changePassword(
                    KEYCLOAK_ID, USERNAME, CURRENT_SESSION, request("OldPass123", "NewPass123", "NewPass123"));

            verify(keycloakSyncService, never()).terminateSession(anyString());
        }

        @Test
        @DisplayName("should still succeed when session termination fails (best-effort)")
        void shouldSucceedWhenSessionTerminationFails() {
            when(keycloakSyncService.listUserSessions(KEYCLOAK_ID))
                    .thenThrow(new RuntimeException("Keycloak sessions endpoint down"));

            assertThatCode(() -> changePasswordService.changePassword(
                    KEYCLOAK_ID, USERNAME, CURRENT_SESSION, request("OldPass123", "NewPass123", "NewPass123")))
                    .doesNotThrowAnyException();

            // The password change itself completed before the best-effort cleanup.
            verify(keycloakSyncService).resetUserPassword(KEYCLOAK_ID, "NewPass123", false);
            verify(authAuditService).record(AuthEventType.PASSWORD_CHANGED, USERNAME, KEYCLOAK_ID, null);
        }
    }

    // -----------------------------------------------------------------------
    // Validation guards (before any Keycloak call)
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("changePassword() — validation guards")
    class ValidationGuards {

        @Test
        @DisplayName("should reject when new password and confirm password differ, before touching Keycloak")
        void shouldRejectWhenNewAndConfirmDiffer() {
            assertThatThrownBy(() -> changePasswordService.changePassword(
                    KEYCLOAK_ID, USERNAME, CURRENT_SESSION, request("OldPass123", "NewPass123", "Mismatch999")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("New password and confirm password do not match");

            verifyNoKeycloakSideEffects();
        }

        @Test
        @DisplayName("should reject when new password equals current password, before touching Keycloak")
        void shouldRejectWhenNewEqualsCurrent() {
            assertThatThrownBy(() -> changePasswordService.changePassword(
                    KEYCLOAK_ID, USERNAME, CURRENT_SESSION, request("SamePass123", "SamePass123", "SamePass123")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("New password must be different from the current password");

            // current-password verification must not even be attempted
            verify(keycloakAuthClient, never()).verifyCurrentPassword(anyString(), anyString());
            verifyNoKeycloakSideEffects();
        }
    }

    // -----------------------------------------------------------------------
    // Wrong current password
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("changePassword() — wrong current password")
    class WrongCurrentPassword {

        @Test
        @DisplayName("should propagate InvalidCredentialsException and not reset, audit, or terminate")
        void shouldPropagateAndNotProceed() {
            doThrow(new InvalidCredentialsException("Current password is incorrect"))
                    .when(keycloakAuthClient).verifyCurrentPassword(USERNAME, "WrongPass123");

            assertThatThrownBy(() -> changePasswordService.changePassword(
                    KEYCLOAK_ID, USERNAME, CURRENT_SESSION, request("WrongPass123", "NewPass123", "NewPass123")))
                    .isInstanceOf(InvalidCredentialsException.class)
                    .hasMessage("Current password is incorrect");

            verify(keycloakSyncService, never()).resetUserPassword(anyString(), anyString(), anyBoolean());
            verify(authAuditService, never()).record(any(), anyString(), anyString(), any());
            verify(keycloakSyncService, never()).listUserSessions(anyString());
        }
    }

    // Asserts the password was neither changed nor audited.
    private void verifyNoKeycloakSideEffects() {
        verify(keycloakSyncService, never()).resetUserPassword(anyString(), anyString(), anyBoolean());
        verify(authAuditService, never()).record(any(), anyString(), anyString(), any());
        verify(keycloakSyncService, never()).listUserSessions(anyString());
    }
}
