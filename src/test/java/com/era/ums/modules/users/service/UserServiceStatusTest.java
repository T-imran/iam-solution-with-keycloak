package com.era.ums.modules.users.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.users.mapper.UserMapper;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService - updateUserStatus")
public class UserServiceStatusTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    private static final String KEYCLOAK_ID = "test-keycloak-uuid-123";

    private KeycloakUserRepresentation existingUser() {
        KeycloakUserRepresentation user = new KeycloakUserRepresentation();
        user.setId(KEYCLOAK_ID);
        user.setUsername("testuser");
        user.setEmail("test@ums.local");
        user.setEnabled(true);
        return user;
    }

    // ---------------------------------------------------------------
    // Disable user
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should disable user successfully when user exists")
    void shouldDisableUserSuccessfully() {
        when(keycloakSyncService.getUser(KEYCLOAK_ID)).thenReturn(existingUser());
        doNothing().when(keycloakSyncService).updateUserStatus(KEYCLOAK_ID, false);

        userService.updateUserStatus(KEYCLOAK_ID, false);

        verify(keycloakSyncService).getUser(KEYCLOAK_ID);
        verify(keycloakSyncService).updateUserStatus(KEYCLOAK_ID, false);
    }

    // ---------------------------------------------------------------
    // Enable user
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should enable user successfully when user exists")
    void shouldEnableUserSuccessfully() {
        KeycloakUserRepresentation disabledUser = existingUser();
        disabledUser.setEnabled(false);

        when(keycloakSyncService.getUser(KEYCLOAK_ID)).thenReturn(disabledUser);
        doNothing().when(keycloakSyncService).updateUserStatus(KEYCLOAK_ID, true);

        userService.updateUserStatus(KEYCLOAK_ID, true);

        verify(keycloakSyncService).getUser(KEYCLOAK_ID);
        verify(keycloakSyncService).updateUserStatus(KEYCLOAK_ID, true);
    }

    // ---------------------------------------------------------------
    // User not found
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should throw ResourceNotFoundException when user does not exist")
    void shouldThrowWhenUserNotFound() {
        when(keycloakSyncService.getUser(KEYCLOAK_ID))
                .thenThrow(new ResourceNotFoundException(
                        "User not found with keycloakId: " + KEYCLOAK_ID));

        assertThatThrownBy(() -> userService.updateUserStatus(KEYCLOAK_ID, false))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(KEYCLOAK_ID);

        // Status update must never be called if user lookup fails
        verify(keycloakSyncService, never()).updateUserStatus(any(), anyBoolean());
    }

    // ---------------------------------------------------------------
    // Verify no extra calls
    // ---------------------------------------------------------------

    @Test
    @DisplayName("should not call updateUserStatus more than once per request")
    void shouldCallUpdateStatusExactlyOnce() {
        when(keycloakSyncService.getUser(KEYCLOAK_ID)).thenReturn(existingUser());
        doNothing().when(keycloakSyncService).updateUserStatus(KEYCLOAK_ID, false);

        userService.updateUserStatus(KEYCLOAK_ID, false);

        verify(keycloakSyncService, times(1)).updateUserStatus(KEYCLOAK_ID, false);
    }
}
