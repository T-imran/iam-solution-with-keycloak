package com.era.ums.modules.consent.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakConsentRepresentation;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.consent.dto.ClientConsentResponse;
import com.era.ums.modules.consent.dto.ConsentResponse;
import com.era.ums.modules.consent.dto.UserConsentsResponse;
import com.era.ums.shared.auth.RoleValidator;
import com.era.ums.shared.exception.AccessDeniedException;
import com.era.ums.shared.response.PagedResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConsentService")
class ConsentServiceTest {

    @Mock
    private KeycloakSyncService keycloakSyncService;

    @Mock
    private RoleValidator roleValidator;

    @InjectMocks
    private ConsentService consentService;

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private KeycloakUserRepresentation user(String id, String username, String email) {
        KeycloakUserRepresentation u = new KeycloakUserRepresentation();
        u.setId(id);
        u.setUsername(username);
        u.setEmail(email);
        return u;
    }

    private KeycloakClientRepresentation client(String clientId, String name) {
        KeycloakClientRepresentation c = new KeycloakClientRepresentation();
        c.setClientId(clientId);
        c.setName(name);
        return c;
    }

    private KeycloakConsentRepresentation consent(String clientId, List<String> scopes,
                                                  Long created, Long updated) {
        KeycloakConsentRepresentation c = new KeycloakConsentRepresentation();
        c.setClientId(clientId);
        c.setGrantedClientScopes(scopes);
        c.setCreatedDate(created);
        c.setLastUpdatedDate(updated);
        return c;
    }

    // -----------------------------------------------------------------------
    // API 1 — getAllUserConsents()
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getAllUserConsents()")
    class GetAllUserConsents {

        @Test
        @DisplayName("should map users with their consents and resolve client display names")
        void shouldMapUsersWithConsentsAndClientNames() {
            when(keycloakSyncService.listClients())
                    .thenReturn(List.of(client("app1", "App One")));
            when(keycloakSyncService.listAllUsers())
                    .thenReturn(List.of(user("u1", "alice", "alice@test.com")));
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app1", List.of("openid", "email"), 1717900000000L, 1717900500000L)));

            PagedResponse<UserConsentsResponse> result =
                    consentService.getAllUserConsents(null, null, 0, 20);

            assertThat(result.getContent()).hasSize(1);
            UserConsentsResponse uc = result.getContent().get(0);
            assertThat(uc.getUserId()).isEqualTo("u1");
            assertThat(uc.getUsername()).isEqualTo("alice");
            assertThat(uc.getConsents()).hasSize(1);
            ConsentResponse c = uc.getConsents().get(0);
            assertThat(c.getClientId()).isEqualTo("app1");
            assertThat(c.getClientName()).isEqualTo("App One");      // resolved friendly name
            assertThat(c.getGrantedScopes()).containsExactly("openid", "email");
            assertThat(c.getCreatedDate()).isNotNull();
            assertThat(c.getLastUpdatedDate()).isNotNull();
            verify(roleValidator).requireAdminAccess();
        }

        @Test
        @DisplayName("should fall back to clientId when the client has no friendly name")
        void shouldFallBackToClientIdAsName() {
            when(keycloakSyncService.listClients())
                    .thenReturn(List.of(client("app1", null)));
            when(keycloakSyncService.listAllUsers())
                    .thenReturn(List.of(user("u1", "alice", "alice@test.com")));
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app1", List.of("openid"), 1717900000000L, null)));

            ConsentResponse c = consentService.getAllUserConsents(null, null, 0, 20)
                    .getContent().get(0).getConsents().get(0);

            assertThat(c.getClientName()).isEqualTo("app1");
            assertThat(c.getLastUpdatedDate()).isNull();   // null millis → null date
        }

        @Test
        @DisplayName("should filter users by case-insensitive username contains")
        void shouldFilterByUsername() {
            when(keycloakSyncService.listClients()).thenReturn(List.of(client("app1", "App One")));
            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(
                    user("u1", "alice", "alice@test.com"),
                    user("u2", "bob", "bob@test.com")));
            // only the matched user's consents are looked up
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app1", List.of("openid"), 1717900000000L, null)));

            PagedResponse<UserConsentsResponse> result =
                    consentService.getAllUserConsents("ALI", null, 0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getUsername()).isEqualTo("alice");
            verify(keycloakSyncService, never()).getUserConsents("u2");
        }

        @Test
        @DisplayName("should keep only consents for the given clientId and drop users without a match")
        void shouldFilterByClientId() {
            when(keycloakSyncService.listClients())
                    .thenReturn(List.of(client("app1", "App One"), client("app2", "App Two")));
            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(
                    user("u1", "alice", "alice@test.com"),
                    user("u2", "bob", "bob@test.com")));
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app1", List.of("openid"), 1717900000000L, null)));
            when(keycloakSyncService.getUserConsents("u2"))
                    .thenReturn(List.of(consent("app2", List.of("openid"), 1717900000000L, null)));

            PagedResponse<UserConsentsResponse> result =
                    consentService.getAllUserConsents(null, "app1", 0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getUserId()).isEqualTo("u1");
            assertThat(result.getContent().get(0).getConsents()).hasSize(1);
        }

        @Test
        @DisplayName("should throw AccessDeniedException and not call Keycloak when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied")).when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> consentService.getAllUserConsents(null, null, 0, 20))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).listAllUsers();
            verify(keycloakSyncService, never()).listClients();
        }
    }

    // -----------------------------------------------------------------------
    // API 2 — getUserConsents()
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getUserConsents()")
    class GetUserConsents {

        @Test
        @DisplayName("should return all consents for the user, paginated")
        void shouldReturnUserConsents() {
            when(keycloakSyncService.listClients()).thenReturn(List.of(client("app1", "App One")));
            when(keycloakSyncService.getUserConsents("u1")).thenReturn(List.of(
                    consent("app1", List.of("openid"), 1717900000000L, null),
                    consent("app2", List.of("email"), 1717900000000L, null)));

            PagedResponse<ConsentResponse> result = consentService.getUserConsents("u1", 0, 20);

            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent().get(0).getClientName()).isEqualTo("App One");
            assertThat(result.getContent().get(1).getClientName()).isEqualTo("app2"); // unknown → clientId
            verify(roleValidator).requireAdminAccess();
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied")).when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> consentService.getUserConsents("u1", 0, 20))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).getUserConsents(anyString());
        }
    }

    // -----------------------------------------------------------------------
    // API 3 — getClientConsents()
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("getClientConsents()")
    class GetClientConsents {

        @Test
        @DisplayName("should return only users who consented to the client")
        void shouldReturnOnlyConsentingUsers() {
            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(
                    user("u1", "alice", "alice@test.com"),
                    user("u2", "bob", "bob@test.com")));
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app1", List.of("openid", "email"), 1717900000000L, null)));
            when(keycloakSyncService.getUserConsents("u2"))
                    .thenReturn(List.of(consent("app2", List.of("openid"), 1717900000000L, null)));

            PagedResponse<ClientConsentResponse> result = consentService.getClientConsents("app1", 0, 20);

            assertThat(result.getContent()).hasSize(1);
            ClientConsentResponse cc = result.getContent().get(0);
            assertThat(cc.getUserId()).isEqualTo("u1");
            assertThat(cc.getUsername()).isEqualTo("alice");
            assertThat(cc.getGrantedScopes()).containsExactly("openid", "email");
            assertThat(cc.getCreatedDate()).isNotNull();
            verify(roleValidator).requireAdminAccess();
        }

        @Test
        @DisplayName("should return empty page when no user consented to the client")
        void shouldReturnEmptyWhenNoConsent() {
            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(user("u1", "alice", "alice@test.com")));
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app2", List.of("openid"), 1717900000000L, null)));

            assertThat(consentService.getClientConsents("app1", 0, 20).getContent()).isEmpty();
        }

        @Test
        @DisplayName("should throw AccessDeniedException when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied")).when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> consentService.getClientConsents("app1", 0, 20))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).listAllUsers();
        }
    }

    // -----------------------------------------------------------------------
    // API 4 — revokeUserConsent()
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("revokeUserConsent()")
    class RevokeUserConsent {

        @Test
        @DisplayName("should delegate to Keycloak with the user and client")
        void shouldDelegateRevoke() {
            consentService.revokeUserConsent("u1", "app1");

            verify(roleValidator).requireAdminAccess();
            verify(keycloakSyncService).revokeUserConsent("u1", "app1");
        }

        @Test
        @DisplayName("should throw AccessDeniedException and not call Keycloak when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied")).when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> consentService.revokeUserConsent("u1", "app1"))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).revokeUserConsent(anyString(), anyString());
        }
    }

    // -----------------------------------------------------------------------
    // API 5 — revokeAllConsentsForClient()
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("revokeAllConsentsForClient()")
    class RevokeAllConsentsForClient {

        @Test
        @DisplayName("should revoke only for users holding the consent and return the count")
        void shouldRevokeOnlyConsentingUsersAndCount() {
            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(
                    user("u1", "alice", "alice@test.com"),
                    user("u2", "bob", "bob@test.com"),
                    user("u3", "carol", "carol@test.com")));
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app1", List.of("openid"), 1717900000000L, null)));
            when(keycloakSyncService.getUserConsents("u2"))
                    .thenReturn(List.of(consent("app2", List.of("openid"), 1717900000000L, null)));
            when(keycloakSyncService.getUserConsents("u3"))
                    .thenReturn(List.of(consent("app1", List.of("email"), 1717900000000L, null)));

            int revoked = consentService.revokeAllConsentsForClient("app1");

            assertThat(revoked).isEqualTo(2);                          // u1 and u3 only
            verify(keycloakSyncService).revokeUserConsent("u1", "app1");
            verify(keycloakSyncService).revokeUserConsent("u3", "app1");
            verify(keycloakSyncService, never()).revokeUserConsent("u2", "app1");
        }

        @Test
        @DisplayName("should return 0 and revoke nothing when no user holds the consent")
        void shouldReturnZeroWhenNoConsents() {
            when(keycloakSyncService.listAllUsers()).thenReturn(List.of(user("u1", "alice", "alice@test.com")));
            when(keycloakSyncService.getUserConsents("u1"))
                    .thenReturn(List.of(consent("app2", List.of("openid"), 1717900000000L, null)));

            assertThat(consentService.revokeAllConsentsForClient("app1")).isZero();
            verify(keycloakSyncService, never()).revokeUserConsent(eq("u1"), anyString());
        }

        @Test
        @DisplayName("should throw AccessDeniedException and not call Keycloak when not SUPER_ADMIN")
        void shouldThrowAccessDeniedWhenNotSuperAdmin() {
            doThrow(new AccessDeniedException("Access denied")).when(roleValidator).requireAdminAccess();

            assertThatThrownBy(() -> consentService.revokeAllConsentsForClient("app1"))
                    .isInstanceOf(AccessDeniedException.class);

            verify(keycloakSyncService, never()).listAllUsers();
            verify(keycloakSyncService, never()).revokeUserConsent(anyString(), anyString());
        }
    }
}
