package com.era.ums.modules.bruteforce.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.bruteforce.dto.BruteForceConfigRequest;
import com.era.ums.modules.bruteforce.dto.BruteForceConfigResponse;
import com.era.ums.modules.bruteforce.dto.LockedUserResponse;
import com.era.ums.modules.bruteforce.dto.UserBruteForceStatusResponse;
import com.era.ums.shared.auth.RoleValidator;
import com.era.ums.shared.exception.AccessDeniedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("BruteForceService")
class BruteForceServiceTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @Mock
    private RoleValidator roleValidator;

    @InjectMocks
    private BruteForceService bruteForceService;

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private Map<String, Object> realmData() {
        Map<String, Object> realm = new HashMap<>();
        realm.put("bruteForceProtected", true);
        realm.put("permanentLockout", false);
        realm.put("failureFactor", 10);
        realm.put("waitIncrementSeconds", 60);
        realm.put("maxFailureWaitSeconds", 900);
        realm.put("maxDeltaTimeSeconds", 43200);
        realm.put("quickLoginCheckMilliSeconds", 1000L);
        realm.put("minimumQuickLoginWaitSeconds", 60);
        realm.put("bruteForceStrategy", "MULTIPLE");
        realm.put("maxSecondaryAuthFailures", 3);
        realm.put("maxTemporaryLockouts", 0);
        return realm;
    }

    private BruteForceConfigRequest validRequest() {
        BruteForceConfigRequest request = new BruteForceConfigRequest();
        request.setBruteForceProtected(true);
        request.setPermanentLockout(false);
        request.setMaxLoginFailures(10);
        request.setWaitIncrementSeconds(60);
        request.setMaxFailureWaitSeconds(900);
        request.setFailureResetTimeSeconds(43200);
        request.setQuickLoginCheckMilliSeconds(1000L);
        request.setMinimumQuickLoginWaitSeconds(60);
        request.setBruteForceStrategy("MULTIPLE");
        request.setMaxSecondaryAuthenticationFailures(3);
        request.setMaxTemporaryLockouts(0);
        return request;
    }

    private KeycloakUserRepresentation userWith(String id, String username, String email) {
        KeycloakUserRepresentation user = new KeycloakUserRepresentation();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(email);
        return user;
    }

    private Map<String, Object> bruteForceStatus(boolean disabled, int numFailures, long lastFailure) {
        Map<String, Object> status = new HashMap<>();
        status.put("disabled", disabled);
        status.put("numFailures", numFailures);
        status.put("lastFailure", lastFailure);
        status.put("lastIPFailure", "10.0.0.1");
        return status;
    }

    // -----------------------------------------------------------------------
    // API 1 — GET /config
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getConfig()")
    class GetConfig {

        @Test
        @DisplayName("should return all brute force fields correctly mapped")
        void shouldReturnAllFieldsCorrectlyMapped() {
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realmData());

            BruteForceConfigResponse response = bruteForceService.getConfig();

            assertThat(response.isBruteForceProtected()).isTrue();
            assertThat(response.isPermanentLockout()).isFalse();
            assertThat(response.getMaxLoginFailures()).isEqualTo(10);
            assertThat(response.getWaitIncrementSeconds()).isEqualTo(60);
            assertThat(response.getMaxFailureWaitSeconds()).isEqualTo(900);
            assertThat(response.getFailureResetTimeSeconds()).isEqualTo(43200);
            assertThat(response.getQuickLoginCheckMilliSeconds()).isEqualTo(1000L);
            assertThat(response.getMinimumQuickLoginWaitSeconds()).isEqualTo(60);
            assertThat(response.getBruteForceStrategy()).isEqualTo("MULTIPLE");
            assertThat(response.getMaxSecondaryAuthenticationFailures()).isEqualTo(3);
            assertThat(response.getMaxTemporaryLockouts()).isEqualTo(0);
            verify(roleValidator).requireAdminAccess();
        }

        @Test
        @DisplayName("should compute mode DISABLED when bruteForceProtected is false")
        void shouldComputeModeDisabled() {
            Map<String, Object> realm = realmData();
            realm.put("bruteForceProtected", false);
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realm);

            assertThat(bruteForceService.getConfig().getMode()).isEqualTo("DISABLED");
        }

        @Test
        @DisplayName("should compute mode LOCKOUT_TEMPORARILY when protected and not permanent")
        void shouldComputeModeLockoutTemporarily() {
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realmData());

            assertThat(bruteForceService.getConfig().getMode()).isEqualTo("LOCKOUT_TEMPORARILY");
        }

        @Test
        @DisplayName("should compute mode LOCKOUT_PERMANENTLY when permanentLockout true and maxTemporaryLockouts is 0")
        void shouldComputeModeLockoutPermanently() {
            Map<String, Object> realm = realmData();
            realm.put("permanentLockout", true);
            realm.put("maxTemporaryLockouts", 0);
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realm);

            assertThat(bruteForceService.getConfig().getMode()).isEqualTo("LOCKOUT_PERMANENTLY");
        }

        @Test
        @DisplayName("should compute mode LOCKOUT_PERMANENTLY_AFTER_TEMPORARY when permanentLockout true and maxTemporaryLockouts > 0")
        void shouldComputeModeLockoutPermanentlyAfterTemporary() {
            Map<String, Object> realm = realmData();
            realm.put("permanentLockout", true);
            realm.put("maxTemporaryLockouts", 3);
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realm);

            assertThat(bruteForceService.getConfig().getMode()).isEqualTo("LOCKOUT_PERMANENTLY_AFTER_TEMPORARY");
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied: SUPER_ADMIN role required"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> bruteForceService.getConfig())
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining("SUPER_ADMIN");

            verify(keycloakSyncService, never()).getBruteForceConfig();
        }
    }

    // -----------------------------------------------------------------------
    // API 2 — PUT /config
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("updateConfig()")
    class UpdateConfig {

        @Test
        @DisplayName("should call updateBruteForceConfig and return refreshed config")
        void shouldUpdateAndReturnRefreshedConfig() {
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realmData());

            BruteForceConfigResponse response = bruteForceService.updateConfig(validRequest());

            assertThat(response).isNotNull();
            assertThat(response.getMaxLoginFailures()).isEqualTo(10);
            verify(roleValidator).requireAdminAccess();
            verify(keycloakSyncService).updateBruteForceConfig(any());
            verify(keycloakSyncService).getBruteForceConfig();
        }

        @Test
        @DisplayName("should translate maxLoginFailures → failureFactor and failureResetTimeSeconds → maxDeltaTimeSeconds")
        void shouldTranslateFieldNamesToKeycloakKeys() {
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realmData());
            BruteForceConfigRequest request = validRequest();
            request.setMaxLoginFailures(15);
            request.setFailureResetTimeSeconds(86400);

            bruteForceService.updateConfig(request);

            verify(keycloakSyncService).updateBruteForceConfig(argThat(payload ->
                    Integer.valueOf(15).equals(payload.get("failureFactor")) &&
                    Integer.valueOf(86400).equals(payload.get("maxDeltaTimeSeconds")) &&
                    !payload.containsKey("maxLoginFailures") &&
                    !payload.containsKey("failureResetTimeSeconds")
            ));
        }

        @Test
        @DisplayName("should translate maxSecondaryAuthenticationFailures → maxSecondaryAuthFailures")
        void shouldTranslateSecondaryAuthFieldName() {
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realmData());
            BruteForceConfigRequest request = validRequest();
            request.setMaxSecondaryAuthenticationFailures(5);

            bruteForceService.updateConfig(request);

            verify(keycloakSyncService).updateBruteForceConfig(argThat(payload ->
                    Integer.valueOf(5).equals(payload.get("maxSecondaryAuthFailures")) &&
                    !payload.containsKey("maxSecondaryAuthenticationFailures")
            ));
        }

        @Test
        @DisplayName("should uppercase bruteForceStrategy before sending to Keycloak")
        void shouldUppercaseBruteForceStrategy() {
            when(keycloakSyncService.getBruteForceConfig()).thenReturn(realmData());
            BruteForceConfigRequest request = validRequest();
            request.setBruteForceStrategy("linear");

            bruteForceService.updateConfig(request);

            verify(keycloakSyncService).updateBruteForceConfig(argThat(payload ->
                    "LINEAR".equals(payload.get("bruteForceStrategy"))
            ));
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> bruteForceService.updateConfig(validRequest()))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).updateBruteForceConfig(any());
        }
    }

    // -----------------------------------------------------------------------
    // API 3 — GET /users/{userId}/status
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getUserStatus()")
    class GetUserStatus {

        @Test
        @DisplayName("should return locked=true when Keycloak marks user as disabled")
        void shouldReturnLockedTrue() {
            String userId = "user-abc";
            when(keycloakSyncService.getUserBruteForceStatus(userId))
                    .thenReturn(bruteForceStatus(true, 5, 1780914548033L));

            UserBruteForceStatusResponse response = bruteForceService.getUserStatus(userId);

            assertThat(response.getUserId()).isEqualTo(userId);
            assertThat(response.isLocked()).isTrue();
            assertThat(response.getNumFailures()).isEqualTo(5);
            assertThat(response.getLastFailure()).isNotNull();
            assertThat(response.getLastIPFailure()).isEqualTo("10.0.0.1");
            verify(roleValidator).requireAdminAccess();
        }

        @Test
        @DisplayName("should return locked=false when user is not disabled")
        void shouldReturnLockedFalse() {
            String userId = "user-abc";
            when(keycloakSyncService.getUserBruteForceStatus(userId))
                    .thenReturn(bruteForceStatus(false, 2, 1780914548033L));

            assertThat(bruteForceService.getUserStatus(userId).isLocked()).isFalse();
        }

        @Test
        @DisplayName("should return null lastFailure when millis is 0 (no failures yet)")
        void shouldReturnNullLastFailureWhenNoFailures() {
            when(keycloakSyncService.getUserBruteForceStatus("user-abc"))
                    .thenReturn(bruteForceStatus(false, 0, 0L));

            assertThat(bruteForceService.getUserStatus("user-abc").getLastFailure()).isNull();
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> bruteForceService.getUserStatus("user-abc"))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).getUserBruteForceStatus(any());
        }
    }

    // -----------------------------------------------------------------------
    // API 4 — DELETE /users/{userId}/unlock
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("unlockUser()")
    class UnlockUser {

        @Test
        @DisplayName("should delegate to clearUserBruteForce with correct userId")
        void shouldClearBruteForceForUser() {
            String userId = "user-abc";

            bruteForceService.unlockUser(userId);

            verify(roleValidator).requireAdminAccess();
            verify(keycloakSyncService).clearUserBruteForce(eq(userId));
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> bruteForceService.unlockUser("user-abc"))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).clearUserBruteForce(any());
        }
    }

    // -----------------------------------------------------------------------
    // API 5 — DELETE /users/unlock
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("unlockAllUsers()")
    class UnlockAllUsers {

        @Test
        @DisplayName("should delegate to clearAllBruteForce")
        void shouldClearBruteForceForAllUsers() {
            bruteForceService.unlockAllUsers();

            verify(roleValidator).requireAdminAccess();
            verify(keycloakSyncService).clearAllBruteForce();
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> bruteForceService.unlockAllUsers())
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).clearAllBruteForce();
        }
    }

    // -----------------------------------------------------------------------
    // API 6 — GET /users/locked
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getLockedUsers()")
    class GetLockedUsers {

        @Test
        @DisplayName("should return only locked users from the full user list")
        void shouldReturnOnlyLockedUsers() {
            KeycloakUserRepresentation locked = userWith("id-1", "john", "john@test.com");
            KeycloakUserRepresentation unlocked = userWith("id-2", "jane", "jane@test.com");

            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(locked, unlocked));
            when(keycloakSyncService.getUserBruteForceStatus("id-1"))
                    .thenReturn(bruteForceStatus(true, 5, 1780914548033L));
            when(keycloakSyncService.getUserBruteForceStatus("id-2"))
                    .thenReturn(bruteForceStatus(false, 1, 1780914548033L));

            var result = bruteForceService.getLockedUsers(0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getUserId()).isEqualTo("id-1");
            assertThat(result.getContent().get(0).getUsername()).isEqualTo("john");
            assertThat(result.getContent().get(0).getEmail()).isEqualTo("john@test.com");
            assertThat(result.getContent().get(0).getNumFailures()).isEqualTo(5);
            assertThat(result.getContent().get(0).getLastFailure()).isNotNull();
            assertThat(result.getTotalElements()).isEqualTo(1);
            verify(roleValidator).requireAdminAccess();
        }

        @Test
        @DisplayName("should return empty list when no users are locked")
        void shouldReturnEmptyListWhenNoLockedUsers() {
            KeycloakUserRepresentation user = userWith("id-1", "john", "john@test.com");

            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(user));
            when(keycloakSyncService.getUserBruteForceStatus("id-1"))
                    .thenReturn(bruteForceStatus(false, 0, 0L));

            assertThat(bruteForceService.getLockedUsers(0, 20).getContent()).isEmpty();
        }

        @Test
        @DisplayName("should return empty list and skip status checks when no users exist")
        void shouldReturnEmptyListWhenNoUsers() {
            when(keycloakSyncService.listAllUsers()).thenReturn(List.of());

            assertThat(bruteForceService.getLockedUsers(0, 20).getContent()).isEmpty();
            verify(keycloakSyncService, never()).getUserBruteForceStatus(any());
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> bruteForceService.getLockedUsers(0, 20))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).listAllUsers();
        }
    }
}
