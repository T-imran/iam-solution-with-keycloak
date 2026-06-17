package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAdminClient;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.auth.dto.LoginFailureReason;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserLoginValidationService")
class UserLoginValidationServiceTest {

    @Mock private KeycloakAdminClient keycloakAdminClient;

    @InjectMocks private UserLoginValidationService service;

    private static final String USERNAME = "ahmed.khan";
    private static final String KC_USER_ID = "kc-uuid-111";

    private KeycloakUserRepresentation enabledUser() {
        KeycloakUserRepresentation user = new KeycloakUserRepresentation();
        user.setId(KC_USER_ID);
        user.setUsername(USERNAME);
        user.setEnabled(true);
        return user;
    }

    private KeycloakUserRepresentation disabledUser() {
        KeycloakUserRepresentation user = new KeycloakUserRepresentation();
        user.setId(KC_USER_ID);
        user.setUsername(USERNAME);
        user.setEnabled(false);
        return user;
    }

    // ---------------------------------------------------------------
    // validateUserStatus
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("validateUserStatus")
    class ValidateUserStatus {

        @Test
        @DisplayName("should return INVALID_CREDENTIALS when user is not found in Keycloak")
        void shouldReturnInvalidCredentialsWhenUserNotFound() {
            when(keycloakAdminClient.getUserByUsername(USERNAME))
                    .thenThrow(new ResourceNotFoundException("User not found"));

            assertThat(service.validateUserStatus(USERNAME))
                    .isEqualTo(LoginFailureReason.INVALID_CREDENTIALS);
        }

        @Test
        @DisplayName("should return USER_DISABLED when the account is disabled")
        void shouldReturnUserDisabledForDisabledAccount() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(disabledUser());

            assertThat(service.validateUserStatus(USERNAME))
                    .isEqualTo(LoginFailureReason.USER_DISABLED);
        }

        @Test
        @DisplayName("should return ACCOUNT_TEMPORARILY_LOCKED when brute-force status shows disabled=true")
        void shouldReturnLockedWhenBruteForceDisabled() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(enabledUser());
            when(keycloakAdminClient.getBruteForceStatus(KC_USER_ID))
                    .thenReturn(Map.of("disabled", true, "numFailures", 5));

            assertThat(service.validateUserStatus(USERNAME))
                    .isEqualTo(LoginFailureReason.ACCOUNT_TEMPORARILY_LOCKED);
        }

        @Test
        @DisplayName("should return INVALID_CREDENTIALS when account is enabled and not locked")
        void shouldReturnInvalidCredentialsForEnabledNotLockedUser() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(enabledUser());
            when(keycloakAdminClient.getBruteForceStatus(KC_USER_ID))
                    .thenReturn(Map.of("disabled", false));

            assertThat(service.validateUserStatus(USERNAME))
                    .isEqualTo(LoginFailureReason.INVALID_CREDENTIALS);
        }

        @Test
        @DisplayName("should return INVALID_CREDENTIALS when brute-force API throws — failure must not block diagnosis")
        void shouldReturnInvalidCredentialsWhenBruteForceApiFails() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(enabledUser());
            when(keycloakAdminClient.getBruteForceStatus(KC_USER_ID))
                    .thenThrow(new RuntimeException("Keycloak unavailable"));

            assertThat(service.validateUserStatus(USERNAME))
                    .isEqualTo(LoginFailureReason.INVALID_CREDENTIALS);
        }

        @Test
        @DisplayName("should return INVALID_CREDENTIALS when brute-force status has no 'disabled' key")
        void shouldReturnInvalidCredentialsWhenDisabledKeyAbsent() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(enabledUser());
            when(keycloakAdminClient.getBruteForceStatus(KC_USER_ID))
                    .thenReturn(Map.of("numFailures", 2));

            assertThat(service.validateUserStatus(USERNAME))
                    .isEqualTo(LoginFailureReason.INVALID_CREDENTIALS);
        }
    }
}
