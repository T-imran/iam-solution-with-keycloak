package com.era.ums.modules.consent.swagger;

import com.era.ums.modules.consent.dto.ClientConsentResponse;
import com.era.ums.modules.consent.dto.ConsentResponse;
import com.era.ums.modules.consent.dto.RevokeAllConsentsResponse;
import com.era.ums.modules.consent.dto.UserConsentsResponse;
import com.era.ums.shared.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "User Consent Management", description = "APIs for managing user consents across clients. All endpoints require SUPER_ADMIN role.")
@SecurityRequirement(name = "bearerAuth")
public interface ConsentControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — GET /consents
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Get all users with their consents",
            description = """
                    Returns a paginated list of all users along with the consents they have granted across all clients.

                    Optional filters:
                    - `username` — case-insensitive partial match on username
                    - `clientId` — only return users who have a consent for this client (and only that consent in their list)

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Users with consents retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                            "username": "john.doe",
                                            "email": "john.doe@example.com",
                                            "consents": [
                                              {
                                                "clientId": "account",
                                                "clientName": "Account Console",
                                                "grantedScopes": ["profile", "email"],
                                                "createdDate": "2026-06-09T10:33:12.232Z"
                                              }
                                            ]
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-09T10:50:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<PagedResponse<UserConsentsResponse>>> getAllUserConsents(
            @Parameter(description = "Case-insensitive partial username filter") @RequestParam(required = false) String username,
            @Parameter(description = "Only return users consented to this client") @RequestParam(required = false) String clientId,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 2 — GET /users/{userId}/consents
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Get all consents for a specific user",
            description = """
                    Returns a paginated list of every consent the given user has granted, one entry per client.

                    Each entry includes the clientId, a human-readable clientName, the granted scopes,
                    the date the consent was created and the date it was last updated (ISO 8601 UTC).

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "User consents retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "clientId": "account",
                                            "clientName": "Account Console",
                                            "grantedScopes": ["profile", "email"],
                                            "createdDate": "2026-06-09T10:33:12.232Z",
                                            "lastUpdatedDate": "2026-06-09T10:33:12.232Z"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-09T10:50:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<PagedResponse<ConsentResponse>>> getUserConsents(
            @Parameter(description = "User ID of the target user", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable String userId,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /clients/{clientId}/consents
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Get all users who consented to a client",
            description = """
                    Returns a paginated list of all users who have granted consent to the given client,
                    along with the scopes each user granted and the consent creation date.

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Client consents retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                            "username": "john.doe",
                                            "email": "john.doe@example.com",
                                            "grantedScopes": ["profile", "email"],
                                            "createdDate": "2026-06-09T10:33:12.232Z"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-09T10:50:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<PagedResponse<ClientConsentResponse>>> getClientConsents(
            @Parameter(description = "Client identifier (clientId string, not UUID)", example = "consent-demo", required = true)
            @PathVariable String clientId,
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /users/{userId}/consents/{clientId}
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Revoke a user's consent for a client",
            description = """
                    Revokes the given user's consent for the given client. After this call the client
                    must obtain consent again on the user's next login.

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Consent revoked successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Consent revoked successfully",
                                      "timestamp": "2026-06-09T10:55:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role"),
            @ApiResponse(responseCode = "404", description = "Consent not found for the given user and client")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<Void>> revokeUserConsent(
            @Parameter(description = "User ID of the target user", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable String userId,
            @Parameter(description = "Client identifier (clientId string, not UUID)", example = "consent-demo", required = true)
            @PathVariable String clientId);

    // -------------------------------------------------------------------------
    // API 5 — DELETE /clients/{clientId}/consents
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Revoke all users' consents for a client",
            description = """
                    Revokes every user's consent for the given client. Only users actually holding a consent
                    for the client are affected. Returns the number of consents revoked.

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "All consents for the client revoked successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "message": "Consents revoked for all users",
                                        "revokedCount": 12
                                      },
                                      "timestamp": "2026-06-09T11:00:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<RevokeAllConsentsResponse>> revokeAllConsentsForClient(
            @Parameter(description = "Client identifier (clientId string, not UUID)", example = "consent-demo", required = true)
            @PathVariable String clientId);
}
