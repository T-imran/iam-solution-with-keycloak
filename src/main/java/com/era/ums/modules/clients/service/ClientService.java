package com.era.ums.modules.clients.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakClientRepresentation;
import com.era.ums.modules.clients.dto.ClientCreateRequest;
import com.era.ums.modules.clients.dto.ClientResponse;
import com.era.ums.modules.clients.dto.ClientType;
import com.era.ums.modules.clients.dto.ClientUpdateEnabledRequest;
import com.era.ums.shared.exception.AppException;
import com.era.ums.shared.response.PagedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * Business orchestration for the Client Management module.
 * <p>
 * This service owns the high-level workflow; it delegates Keycloak I/O to
 * {@link KeycloakSyncService} and type-to-config translation to
 * {@link ClientTypeTemplateFactory}.
 */

@Service
@Slf4j
public class ClientService {

    private final KeycloakSyncService keycloakSyncService;
    private final ClientTypeTemplateFactory templateFactory;

    private static final int CLIENT_FETCH_LIMIT = 1000;

    public ClientService(KeycloakSyncService keycloakSyncService,
                         ClientTypeTemplateFactory templateFactory) {
        this.keycloakSyncService    = keycloakSyncService;
        this.templateFactory = templateFactory;
    }

    /**
     * Registers a new client in Keycloak based on the provided request.
     * Validates that the clientId is unique, applies type-specific settings,
     * and returns the created client details.
     * @param request
     * @return
     */
    public ClientResponse register(ClientCreateRequest request) {

        if (keycloakSyncService.clientIdExists(request.getClientId())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Client ID already exists: " + request.getClientId());
        }

        // Start from the type template, then overlay identity fields
        KeycloakClientRepresentation payload = templateFactory.templateFor(request.getType());
        payload.setClientId(request.getClientId());
        payload.setName(request.getName());
        payload.setDescription(request.getDescription());

        String uuid = keycloakSyncService.createClient(payload);
        log.info("Registered client clientId={} type={} uuid={}", request.getClientId(), request.getType(), uuid);

        // Fetch fresh from Keycloak to ensure the response reflects what was stored
        KeycloakClientRepresentation created =
                keycloakSyncService.getClientById(uuid);

        return toResponse(created, request.getType());
    }

    /**
     * Returns paginated UMS-managed clients.
     *
     * Keycloak's GET /clients endpoint returns partial representations and does
     * NOT reliably include attributes. Because client type detection depends on
     * the custom "ums-managed" attribute, the flow becomes:
     *
     * 1. Fetch a large batch of client summaries from Keycloak
     * 2. Fetch full representation per client
     * 3. Filter only UMS-managed clients
     * 4. Apply pagination in memory AFTER filtering
     *
     * Pagination must happen after filtering; otherwise page 0 could appear empty
     * while later pages contain valid UMS-managed clients because Keycloak applies
     * pagination before our custom filtering logic.
     */
    public PagedResponse<ClientResponse> list(String search,
                                              int page,
                                              int size) {

        // Fetch a sufficiently large batch from Keycloak because
        // filtering depends on full client attributes.
        List<KeycloakClientRepresentation> raw =
                keycloakSyncService.listClients(CLIENT_FETCH_LIMIT);

        List<ClientResponse> filtered = raw.stream()

                // Full representation required because list endpoint
                // omits custom attributes.
                .map(client ->
                        keycloakSyncService.getClientById(client.getId()))

                // Keep only UMS-managed clients and resolve type.
                .flatMap(client ->
                        ClientType.fromObject(client)
                                .map(type -> toResponse(client, type))
                                .stream())

                // local search
                .filter(client -> {

                    if (search == null || search.isBlank()) {
                        return true;
                    }

                    String keyword = search.trim().toLowerCase();

                    return (client.getClientId() != null &&
                            client.getClientId().toLowerCase().contains(keyword))

                            ||

                            (client.getName() != null &&
                                    client.getName().toLowerCase().contains(keyword));
                })

                .toList();

        int totalElements = filtered.size();

        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);

        List<ClientResponse> content =
                filtered.subList(fromIndex, toIndex);

        int totalPages = size > 0
                ? (int) Math.ceil((double) totalElements / size)
                : 0;

        boolean isLast = toIndex >= totalElements;

        return PagedResponse.<ClientResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(isLast)
                .build();
    }

    /**
     * Retrieves a single client by its UUID.
     * @param clientUuid
     * @return
     */
    public ClientResponse getById(String clientUuid) {
        KeycloakClientRepresentation client = keycloakSyncService.getClientById(clientUuid);
        if (client == null) {
            throw new AppException(HttpStatus.NOT_FOUND, "Client not found with id: " + clientUuid);
        }

        ClientType type = ClientType.fromObject(client)
                .orElseThrow(() -> new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to determine client type for client id: " + clientUuid));
        return toResponse(client, type);
    }

    /**
     * Deletes a client by its UUID. Validates the client exists before deletion and logs the operation.
     * @param clientUuid
     */
    public void delete(String clientUuid) {

        KeycloakClientRepresentation client = keycloakSyncService.getClientById(clientUuid);
        if (client == null) {
            throw new AppException(HttpStatus.NOT_FOUND, "Client not found with id: " + clientUuid);
        }

        // Validate if it's UMS-Managed (Throws 500 instantly if Optional.empty())
        ClientType type = ClientType.fromObject(client)
                .orElseThrow(() -> new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to determine client type for client id: " + clientUuid));

        keycloakSyncService.deleteClient(clientUuid);
        log.info("Deleted client uuid={}", clientUuid);
    }

    /**
     * Updates the enabled status of a client. Validates the client exists, applies the update, and returns the updated client details.
     * Note: this operation only updates the enabled status; other fields remain unchanged.
     * @param clientUuid
     * @param request
     * @return
     */
    public ClientResponse updateEnabled(String clientUuid, ClientUpdateEnabledRequest request) {

        // Fetch first to inspect ownership
        KeycloakClientRepresentation clientRep = keycloakSyncService.getClientById(clientUuid);

        // Validate if it's UMS-Managed (Throws 500 instantly if Optional.empty())
        ClientType type = ClientType.fromObject(clientRep)
                .orElseThrow(() -> new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to determine client type for client id: " + clientUuid));

        // Only mutate AFTER ownership validation passes
        keycloakSyncService.setClientEnabled(clientUuid, request.getEnabled());
        log.info("Set enabled={} for client uuid={}", request.getEnabled(), clientUuid);

        return toResponse(clientRep, type); // Use the fetched data (or update its enabled flag locally in memory for response)
    }

    private ClientResponse toResponse(KeycloakClientRepresentation client,
                                      ClientType type) {

        return ClientResponse.builder()
                .id(client.getId())
                .clientId(client.getClientId())
                .name(client.getName())
                .description(client.getDescription())
                .enabled(client.getEnabled())
                .type(type)
                .build();
    }
}
