package com.era.ums.modules.clients.service;


import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.modules.clients.dto.ClientCreateRequest;
import com.era.ums.modules.clients.dto.ClientResponse;
import com.era.ums.modules.clients.dto.ClientType;
import com.era.ums.modules.clients.dto.ClientUpdateEnabledRequest;
import com.era.ums.shared.exception.AppException;
import com.era.ums.shared.response.PagedResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClientServiceTest {

    @Mock private KeycloakSyncService keycloakSyncService;
    @Mock private ClientTypeTemplateFactory templateFactory;

    @InjectMocks private ClientService clientService;

    // -------------------------------------------------------------------------
    // Shared fixtures
    // -------------------------------------------------------------------------

    private KeycloakClientRepresentation serviceRep(String uuid, String clientId) {

        KeycloakClientRepresentation r = KeycloakClientRepresentation.builder()
                .id(uuid)
                .clientId(clientId)
                .name("Some Service")
                .enabled(true)
                .publicClient(false)               // confidential
                .serviceAccountsEnabled(true)      // client_credentials
                .standardFlowEnabled(false)        // no browser login
                .directAccessGrantsEnabled(false)  // no password grant
                .attributes(Map.of("ums-managed", "true"))
                .build();
        return r;
    }

    private KeycloakClientRepresentation webAppRep(String uuid, String clientId) {

        KeycloakClientRepresentation r = KeycloakClientRepresentation.builder()
                .id(uuid)
                .clientId(clientId)
                .name("Some UI")
                .enabled(true)
                .publicClient(true)                 // public
                .serviceAccountsEnabled(false)     // no service account
                .standardFlowEnabled(true)         // authorization code
                .directAccessGrantsEnabled(false)  // no password grant
                .attributes(Map.of("ums-managed", "true"))
                .build();

        return r;
    }

    /** Simulates a Keycloak-internal client — no ums-managed attribute */
    private KeycloakClientRepresentation internalRep(String uuid, String clientId) {

        KeycloakClientRepresentation r = KeycloakClientRepresentation.builder()
                .id(uuid)
                .clientId(clientId)
                .name("${client_" + clientId + "}")
                .enabled(true)
                .publicClient(true)
                .serviceAccountsEnabled(false)
                .standardFlowEnabled(true)
                .build();
        return r;
    }

    // =========================================================================
    // register()
    // =========================================================================

    @Nested
    @DisplayName("register()")
    class Register {

        @Test
        @DisplayName("registers SERVICE client and returns correct response")
        void register_serviceClient_success() {
            var request = new ClientCreateRequest("auth-service", "Auth Service", "desc", ClientType.SERVICE);
            var template = serviceRep(null, null);
            var created  = serviceRep("uuid-1", "auth-service");

            when(keycloakSyncService.clientIdExists("auth-service")).thenReturn(false);
            when(templateFactory.templateFor(ClientType.SERVICE)).thenReturn(template);
            when(keycloakSyncService.createClient(any())).thenReturn("uuid-1");
            when(keycloakSyncService.getClientById("uuid-1")).thenReturn(created);

            ClientResponse response = clientService.register(request);

            assertThat(response.getId()).isEqualTo("uuid-1");
            assertThat(response.getClientId()).isEqualTo("auth-service");
            assertThat(response.getType()).isEqualTo(ClientType.SERVICE);
            assertThat(response.getEnabled()).isTrue();
        }

        @Test
        @DisplayName("registers WEB_APP client and returns correct response")
        void register_webAppClient_success() {
            var request = new ClientCreateRequest("ums-ui", "UMS UI", null, ClientType.WEB_APP);
            var template = webAppRep(null, null);
            var created  = webAppRep("uuid-2", "ums-ui");

            when(keycloakSyncService.clientIdExists("ums-ui")).thenReturn(false);
            when(templateFactory.templateFor(ClientType.WEB_APP)).thenReturn(template);
            when(keycloakSyncService.createClient(any())).thenReturn("uuid-2");
            when(keycloakSyncService.getClientById("uuid-2")).thenReturn(created);

            ClientResponse response = clientService.register(request);

            assertThat(response.getType()).isEqualTo(ClientType.WEB_APP);
            assertThat(response.getClientId()).isEqualTo("ums-ui");
        }

        @Test
        @DisplayName("overlays identity fields onto template before sending to Keycloak")
        void register_overlaysIdentityFieldsOnTemplate() {
            var request  = new ClientCreateRequest("auth-service", "Auth Service", "my desc", ClientType.SERVICE);
            var template = serviceRep(null, null);
            var created  = serviceRep("uuid-1", "auth-service");

            when(keycloakSyncService.clientIdExists(any())).thenReturn(false);
            when(templateFactory.templateFor(any())).thenReturn(template);
            when(keycloakSyncService.createClient(any())).thenReturn("uuid-1");
            when(keycloakSyncService.getClientById(any())).thenReturn(created);

            clientService.register(request);

            verify(keycloakSyncService).createClient(argThat(payload ->
                    "auth-service".equals(payload.getClientId()) &&
                            "Auth Service".equals(payload.getName()) &&
                            "my desc".equals(payload.getDescription())
            ));
        }

        @Test
        @DisplayName("throws BAD_REQUEST when clientId already exists")
        void register_duplicateClientId_throws() {
            var request = new ClientCreateRequest("ums-ui", "UMS UI", null, ClientType.WEB_APP);
            when(keycloakSyncService.clientIdExists("ums-ui")).thenReturn(true);

            assertThatThrownBy(() -> clientService.register(request))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getStatus())
                            .isEqualTo(HttpStatus.BAD_REQUEST));

            verify(keycloakSyncService, never()).createClient(any());
        }
    }

    // =========================================================================
    // list()
    // =========================================================================

    @Nested
    @DisplayName("list()")
    class List_ {

        @Test
        @DisplayName("returns only UMS-managed clients, skipping Keycloak internals")
        void list_filtersOutInternalClients() {
            var svc      = serviceRep("u1", "auth-service");
            var ui       = webAppRep("u2", "ums-ui");
            var internal = internalRep("u3", "account");

            // list returns summaries; each is then fetched individually for full rep
            when(keycloakSyncService.listClients(1000))
                    .thenReturn(List.of(svc, ui, internal));
            when(keycloakSyncService.getClientById("u1")).thenReturn(svc);
            when(keycloakSyncService.getClientById("u2")).thenReturn(ui);
            when(keycloakSyncService.getClientById("u3")).thenReturn(internal);

            PagedResponse<ClientResponse> result = clientService.list(null, 0, 10);

            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getContent())
                    .extracting(ClientResponse::getClientId)
                    .containsExactlyInAnyOrder("auth-service", "ums-ui");
        }

        @Test
        @DisplayName("empty list returns valid paged response with zero elements")
        void list_empty_returnsZeroElements() {
            when(keycloakSyncService.listClients(1000)).thenReturn(List.of());

            PagedResponse<ClientResponse> result = clientService.list(null, 0, 10);

            assertThat(result.getContent()).isEmpty();
            assertThat(result.getTotalElements()).isZero();
            assertThat(result.isLast()).isTrue();
        }

        @Test
        @DisplayName("search filters by clientId partial match")
        void list_search_filtersByClientId() {
            var ui1 = webAppRep("u1", "ums-ui");
            var ui2 = webAppRep("u2", "los-ui");
            var svc = serviceRep("u3", "auth-service");

            when(keycloakSyncService.listClients(1000)).thenReturn(List.of(ui1, ui2, svc));
            when(keycloakSyncService.getClientById("u1")).thenReturn(ui1);
            when(keycloakSyncService.getClientById("u2")).thenReturn(ui2);
            when(keycloakSyncService.getClientById("u3")).thenReturn(svc);

            PagedResponse<ClientResponse> result = clientService.list("ui", 0, 10);

            assertThat(result.getContent())
                    .extracting(ClientResponse::getClientId)
                    .containsExactlyInAnyOrder("ums-ui", "los-ui");
        }

        @Test
        @DisplayName("search is case-insensitive")
        void list_search_caseInsensitive() {
            var ui = webAppRep("u1", "ums-ui");

            when(keycloakSyncService.listClients(1000)).thenReturn(List.of(ui));
            when(keycloakSyncService.getClientById("u1")).thenReturn(ui);

            PagedResponse<ClientResponse> result = clientService.list("UMS", 0, 10);

            assertThat(result.getContent()).hasSize(1);
        }

        @Test
        @DisplayName("pagination slices correctly — page 0")
        void list_pagination_pageZero() {
            List<KeycloakClientRepresentation> reps = java.util.stream.IntStream.range(0, 5)
                    .mapToObj(i -> webAppRep("u" + i, "client-" + i))
                    .toList();

            when(keycloakSyncService.listClients(1000)).thenReturn(reps);
            reps.forEach(r -> when(keycloakSyncService.getClientById(r.getId())).thenReturn(r));

            PagedResponse<ClientResponse> result = clientService.list(null, 0, 3);

            assertThat(result.getContent()).hasSize(3);
            assertThat(result.getTotalElements()).isEqualTo(5);
            assertThat(result.getTotalPages()).isEqualTo(2);
            assertThat(result.isLast()).isFalse();
        }

        @Test
        @DisplayName("pagination slices correctly — last page")
        void list_pagination_lastPage() {
            List<KeycloakClientRepresentation> reps = java.util.stream.IntStream.range(0, 5)
                    .mapToObj(i -> webAppRep("u" + i, "client-" + i))
                    .toList();

            when(keycloakSyncService.listClients(1000)).thenReturn(reps);
            reps.forEach(r -> when(keycloakSyncService.getClientById(r.getId())).thenReturn(r));

            PagedResponse<ClientResponse> result = clientService.list(null, 1, 3);

            assertThat(result.getContent()).hasSize(2); // remaining 2
            assertThat(result.isLast()).isTrue();
        }
    }

    // =========================================================================
    // getById()
    // =========================================================================

    @Nested
    @DisplayName("getById()")
    class GetById {

        @Test
        @DisplayName("returns client response for existing UMS-managed client")
        void getById_existing_returnsResponse() {
            var rep = serviceRep("uuid-1", "auth-service");
            when(keycloakSyncService.getClientById("uuid-1")).thenReturn(rep);

            ClientResponse response = clientService.getById("uuid-1");

            assertThat(response.getId()).isEqualTo("uuid-1");
            assertThat(response.getType()).isEqualTo(ClientType.SERVICE);
        }

        @Test
        @DisplayName("throws NOT_FOUND when client does not exist")
        void getById_missing_throwsNotFound() {
            when(keycloakSyncService.getClientById("bad-uuid")).thenReturn(null);

            assertThatThrownBy(() -> clientService.getById("bad-uuid"))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getStatus())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }

        @Test
        @DisplayName("throws INTERNAL_SERVER_ERROR for non-UMS-managed client")
        void getById_nonUmsClient_throwsInternalError() {
            var internal = internalRep("uuid-3", "account");
            when(keycloakSyncService.getClientById("uuid-3")).thenReturn(internal);

            assertThatThrownBy(() -> clientService.getById("uuid-3"))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getStatus())
                            .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
        }
    }

    // =========================================================================
    // delete()
    // =========================================================================

    @Nested
    @DisplayName("delete()")
    class Delete {

        @Test
        @DisplayName("deletes existing client successfully")
        void delete_existing_succeeds() {
            var rep = serviceRep("uuid-1", "auth-service");
            when(keycloakSyncService.getClientById("uuid-1")).thenReturn(rep);

            clientService.delete("uuid-1");

            verify(keycloakSyncService).deleteClient("uuid-1");
        }

        @Test
        @DisplayName("throws NOT_FOUND when client does not exist")
        void delete_missing_throwsNotFound() {
            when(keycloakSyncService.getClientById("bad-uuid")).thenReturn(null);

            assertThatThrownBy(() -> clientService.delete("bad-uuid"))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getStatus())
                            .isEqualTo(HttpStatus.NOT_FOUND));

            verify(keycloakSyncService, never()).deleteClient(any());
        }
    }

    // =========================================================================
    // updateEnabled()
    // =========================================================================

    @Nested
    @DisplayName("updateEnabled()")
    class UpdateEnabled {

        @Test
        @DisplayName("disables client and returns updated response")
        void updateEnabled_disable_succeeds() {
            var updated = webAppRep("uuid-2", "ums-ui");
            updated.setEnabled(false);

            when(keycloakSyncService.getClientById("uuid-2")).thenReturn(updated);

            ClientResponse response = clientService.updateEnabled("uuid-2",
                    new ClientUpdateEnabledRequest(false));

            verify(keycloakSyncService).setClientEnabled("uuid-2", false);
            assertThat(response.getEnabled()).isFalse();
        }

        @Test
        @DisplayName("re-enables client and returns updated response")
        void updateEnabled_enable_succeeds() {
            var updated = webAppRep("uuid-2", "ums-ui");
            updated.setEnabled(true);

            when(keycloakSyncService.getClientById("uuid-2")).thenReturn(updated);

            ClientResponse response = clientService.updateEnabled("uuid-2",
                    new ClientUpdateEnabledRequest(true));

            verify(keycloakSyncService).setClientEnabled("uuid-2", true);
            assertThat(response.getEnabled()).isTrue();
        }

        @Test
        @DisplayName("throws INTERNAL_SERVER_ERROR if updated client is not UMS-managed")
        void updateEnabled_nonUmsClient_throwsInternalError() {
            var internal = internalRep("uuid-3", "account");
            when(keycloakSyncService.getClientById("uuid-3")).thenReturn(internal);

            assertThatThrownBy(() -> clientService.updateEnabled("uuid-3",
                    new ClientUpdateEnabledRequest(false)))
                    .isInstanceOf(AppException.class)
                    .satisfies(ex -> assertThat(((AppException) ex).getStatus())
                            .isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
        }
    }
}