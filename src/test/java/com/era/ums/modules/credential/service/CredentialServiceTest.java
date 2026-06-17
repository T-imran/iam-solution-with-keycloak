package com.era.ums.modules.credential.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.modules.credential.dto.CredentialItemResponse;
import com.era.ums.modules.credential.dto.ResetPasswordRequest;
import com.era.ums.modules.credential.dto.ResetPasswordResponse;
import com.era.ums.shared.auth.RoleValidator;
import com.era.ums.shared.exception.AccessDeniedException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CredentialService")
class CredentialServiceTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @Mock
    private RoleValidator roleValidator;

    // CredentialService uses a real ObjectMapper to parse Keycloak's credentialData JSON,
    // so it is wired with a genuine instance rather than a mock.
    private CredentialService credentialService;

    @BeforeEach
    void setUp() {
        credentialService = new CredentialService(keycloakSyncService, roleValidator, new ObjectMapper());
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private ResetPasswordRequest resetRequest(String password, String confirm, boolean temporary) {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setPassword(password);
        request.setConfirmPassword(confirm);
        request.setTemporary(temporary);
        return request;
    }

    private Map<String, Object> credentialRaw(String id, String userLabel, Long createdDate, String credentialDataJson) {
        Map<String, Object> raw = new HashMap<>();
        raw.put("id", id);
        raw.put("type", "password");
        raw.put("userLabel", userLabel);
        raw.put("createdDate", createdDate);
        raw.put("credentialData", credentialDataJson);
        return raw;
    }

    // -----------------------------------------------------------------------
    // resetUserPassword()
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("resetUserPassword()")
    class ResetUserPassword {

        @Test
        @DisplayName("should reset a permanent password and return success message")
        void shouldResetPermanentPassword() {
            ResetPasswordResponse response =
                    credentialService.resetUserPassword("kc-1", resetRequest("Secret123", "Secret123", false));

            assertThat(response.getMessage()).isEqualTo("Password reset successfully.");
            assertThat(response.isTemporary()).isFalse();
            verify(roleValidator).requireAdminAccess();
            verify(keycloakSyncService).resetPassword("kc-1", "Secret123", false);
        }

        @Test
        @DisplayName("should set a temporary password and return the must-change message")
        void shouldSetTemporaryPassword() {
            ResetPasswordResponse response =
                    credentialService.resetUserPassword("kc-1", resetRequest("Secret123", "Secret123", true));

            assertThat(response.getMessage())
                    .isEqualTo("Temporary password set. User must change password on next login.");
            assertThat(response.isTemporary()).isTrue();
            verify(keycloakSyncService).resetPassword("kc-1", "Secret123", true);
        }

        @Test
        @DisplayName("should throw IllegalArgumentException when password and confirmPassword differ")
        void shouldThrowWhenPasswordsDoNotMatch() {
            assertThatThrownBy(() ->
                    credentialService.resetUserPassword("kc-1", resetRequest("Secret123", "Different456", false)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Passwords do not match");

            verify(keycloakSyncService, never()).resetPassword(anyString(), anyString(), anyBoolean());
        }

        @Test
        @DisplayName("should throw AccessDeniedException and not touch Keycloak when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied: SUPER_ADMIN role required"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() ->
                    credentialService.resetUserPassword("kc-1", resetRequest("Secret123", "Secret123", false)))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining("SUPER_ADMIN");

            verify(keycloakSyncService, never()).resetPassword(anyString(), anyString(), anyBoolean());
        }
    }

    // -----------------------------------------------------------------------
    // listUserCredentials()
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("listUserCredentials()")
    class ListUserCredentials {

        @Test
        @DisplayName("should map id, type, userLabel, createdAt and parsed credentialData")
        void shouldMapAllFields() {
            String credentialData = """
                    {"hashIterations":27500,"algorithm":"pbkdf2-sha256","additionalParameters":{"foo":"bar"}}""";
            when(keycloakSyncService.listUserCredentials("kc-1"))
                    .thenReturn(List.of(credentialRaw("cred-1", "Primary", 1717900000000L, credentialData)));

            List<CredentialItemResponse> result = credentialService.listUserCredentials("kc-1");

            assertThat(result).hasSize(1);
            CredentialItemResponse item = result.get(0);
            assertThat(item.getId()).isEqualTo("cred-1");
            assertThat(item.getType()).isEqualTo("password");
            assertThat(item.getUserLabel()).isEqualTo("Primary");
            assertThat(item.getCreatedAt()).isNotNull();
            assertThat(item.getData()).isNotNull();
            assertThat(item.getData().getAlgorithm()).isEqualTo("pbkdf2-sha256");
            assertThat(item.getData().getHashIterations()).isEqualTo(27500);
            assertThat(item.getData().getAdditionalParameters()).containsEntry("foo", "bar");
            verify(roleValidator).requireAdminAccess();
        }

        @Test
        @DisplayName("should default userLabel to 'My password' when null")
        void shouldDefaultUserLabel() {
            when(keycloakSyncService.listUserCredentials("kc-1"))
                    .thenReturn(List.of(credentialRaw("cred-1", null, 1717900000000L, null)));

            assertThat(credentialService.listUserCredentials("kc-1").get(0).getUserLabel())
                    .isEqualTo("My password");
        }

        @Test
        @DisplayName("should return null createdAt when createdDate is absent")
        void shouldReturnNullCreatedAtWhenMissing() {
            when(keycloakSyncService.listUserCredentials("kc-1"))
                    .thenReturn(List.of(credentialRaw("cred-1", "Primary", null, null)));

            assertThat(credentialService.listUserCredentials("kc-1").get(0).getCreatedAt()).isNull();
        }

        @Test
        @DisplayName("should return null data (not throw) when credentialData JSON is malformed")
        void shouldReturnNullDataOnMalformedJson() {
            when(keycloakSyncService.listUserCredentials("kc-1"))
                    .thenReturn(List.of(credentialRaw("cred-1", "Primary", 1717900000000L, "{not-valid-json")));

            assertThat(credentialService.listUserCredentials("kc-1").get(0).getData()).isNull();
        }

        @Test
        @DisplayName("should return an empty list when the user has no credentials")
        void shouldReturnEmptyList() {
            when(keycloakSyncService.listUserCredentials("kc-1")).thenReturn(List.of());

            assertThat(credentialService.listUserCredentials("kc-1")).isEmpty();
        }

        @Test
        @DisplayName("should throw AccessDeniedException and not call Keycloak when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> credentialService.listUserCredentials("kc-1"))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).listUserCredentials(any());
        }
    }
}
