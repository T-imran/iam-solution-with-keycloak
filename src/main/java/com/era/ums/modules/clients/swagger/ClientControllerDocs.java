package com.era.ums.modules.clients.swagger;

import com.era.ums.modules.clients.dto.ClientCreateRequest;
import com.era.ums.modules.clients.dto.ClientResponse;
import com.era.ums.modules.clients.dto.ClientUpdateEnabledRequest;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Client Management", description = "Back-office administrative APIs for registering, modifying, and tracking applications and machine-to-machine clients inside Keycloak.")
@SecurityRequirement(name = "bearerAuth")
public interface ClientControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/clients
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Register a new application client",
            description = """
                    Provisions an OIDC client configuration inside the centralized identity broker (Keycloak).
                    
                    **Type Scoping Rules:**
                    - `WEB_APP` configures a public browser-based application profile.
                    - `SERVICE` configures a confidential machine-to-machine client with service accounts enabled.
                    
                    **Access Rule:** Authorized access restricted to administrative configurations.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Application client registered and provisioned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Client registered successfully",
                                      "data": {
                                        "id": "c1a2b3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                        "clientId": "ums-ui",
                                        "name": "UMS Frontend",
                                        "description": "UMS browser application",
                                        "type": "WEB_APP",
                                        "enabled": true
                                      },
                                      "timestamp": "2026-06-12T07:15:00.104Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid payload validations or format errors failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Conflict — The target clientId is already registered in the realm")
    })
    ResponseEntity<ApiResponse<ClientResponse>> register(@Valid @RequestBody ClientCreateRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/clients
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List paginated application clients",
            description = """
                    Fetches a paginated roster summary of all identity-managed client applications.
                    Supports optional global fuzzy text filtering across names and client identification tags.
                    
                    **Access Rule:** Authorized access restricted to administrative tracking roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Client workspace roster compiled successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "id": "c1a2b3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                            "clientId": "ums-ui",
                                            "name": "UMS Frontend",
                                            "description": "UMS browser application",
                                            "type": "WEB_APP",
                                            "enabled": true
                                          }
                                        ],
                                        "page": 0,
                                        "size": 10,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-12T07:18:00.000Z"
                                    }
                                    """)
                    )
            )
    })
    ResponseEntity<ApiResponse<PagedResponse<ClientResponse>>> list(
            @Parameter(description = "Optional search keyword tracking fuzzy match criteria fields", example = "ums") @RequestParam(required = false) String clientId,
            @Parameter(description = "Zero-indexed pagination block target pointer", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Roster records segment sizing limit boundary configuration", example = "10") @RequestParam(defaultValue = "10") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/clients/{clientUuid}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Fetch explicit client application snapshot",
            description = """
                    Inspects and yields the definitive metadata registration settings structure for a single client entity by its provider tracking key.
                    
                    **Access Rule:** Authorized access restricted to administrative tracking roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Identified client registration details resolved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "id": "c1a2b3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                        "clientId": "ums-ui",
                                        "name": "UMS Frontend",
                                        "description": "UMS browser application",
                                        "type": "WEB_APP",
                                        "enabled": true
                                      },
                                      "timestamp": "2026-06-12T07:22:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target client configuration resource context UUID not found")
    })
    ResponseEntity<ApiResponse<ClientResponse>> getById(
            @Parameter(description = "Internal unique tracking identifier UUID of the client", example = "c1a2b3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d", required = true)
            @PathVariable String clientUuid);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /api/v1/clients/{clientUuid}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Evict client registration context",
            description = """
                    Deletes and completely wipes an identified client registration application template from the broker metadata storage permanently.
                    
                    **Warning Context:** This drops all generated roles, composite scopes, and invalidates active tokens issued by this client application.
                    
                    **Access Rule:** Authorized access restricted to administrative configurations.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Client profile and operational mapping structures removed completely",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Client deleted successfully",
                                      "data": null,
                                      "timestamp": "2026-06-12T07:25:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target reference path context indices mapping target missing")
    })
    ResponseEntity<ApiResponse<String>> delete(
            @Parameter(description = "Internal unique tracking identifier UUID of the client context to evict", example = "c1a2b3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d", required = true)
            @PathVariable String clientUuid);

    // -------------------------------------------------------------------------
    // API 5 — PATCH /api/v1/clients/{clientUuid}/enabled
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Modify client application enabling flag state",
            description = """
                    Performs isolated operational mutations directly evaluating client context scopes.
                    Flipping `enabled: false` cleanly blocks token issuance, user login sessions, and client verification grants processing instantly without tearing down background metadata configurations.
                    
                    **Access Rule:** Authorized access restricted to administrative configuration modification roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Lifecycle operational enabling state modified seamlessly",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Client enabled status updated successfully",
                                      "data": {
                                        "id": "c1a2b3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
                                        "clientId": "ums-ui",
                                        "name": "UMS Frontend",
                                        "description": "UMS browser application",
                                        "type": "WEB_APP",
                                        "enabled": false
                                      },
                                      "timestamp": "2026-06-12T07:35:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid update payload execution parameter validations failed")
    })
    ResponseEntity<ApiResponse<ClientResponse>> updateEnabled(
            @Parameter(description = "Internal unique tracking identifier UUID of the targeted application client", example = "c1a2b3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d", required = true)
            @PathVariable String clientUuid,
            @Valid @RequestBody ClientUpdateEnabledRequest request);
}