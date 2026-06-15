package com.era.ums.modules.credential.swagger;

import com.era.ums.modules.credential.dto.BruteForceConfigRequest;
import com.era.ums.modules.credential.dto.BruteForceConfigResponse;
import com.era.ums.modules.credential.dto.LockedUserResponse;
import com.era.ums.modules.credential.dto.UserBruteForceStatusResponse;
import com.era.ums.shared.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Brute Force Protection", description = "APIs for managing brute force protection settings and locked users. All endpoints require SUPER_ADMIN role.")
@SecurityRequirement(name = "bearerAuth")
public interface BruteForceControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — GET /config
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Get brute force configuration",
            description = """
                    Retrieves the current brute force protection settings for the realm.

                    The `mode` field is a computed summary of the effective lockout behavior:
                    - `DISABLED` — protection is off, no lockouts occur
                    - `LOCKOUT_TEMPORARILY` — users are locked temporarily and recover automatically
                    - `LOCKOUT_PERMANENTLY` — users are locked permanently until an admin unlocks them
                    - `LOCKOUT_PERMANENTLY_AFTER_TEMPORARY` — temporary lockouts escalate to permanent after exceeding `maxTemporaryLockouts`

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Brute force configuration retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "bruteForceProtected": true,
                                        "permanentLockout": false,
                                        "maxLoginFailures": 5,
                                        "waitIncrementSeconds": 60,
                                        "maxFailureWaitSeconds": 900,
                                        "failureResetTimeSeconds": 43200,
                                        "quickLoginCheckMilliSeconds": 1000,
                                        "minimumQuickLoginWaitSeconds": 60,
                                        "bruteForceStrategy": "MULTIPLE",
                                        "maxSecondaryAuthenticationFailures": 3,
                                        "maxTemporaryLockouts": 0,
                                        "mode": "LOCKOUT_TEMPORARILY"
                                      },
                                      "timestamp": "2026-06-09T04:57:05.877Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<BruteForceConfigResponse>> getConfig();

    // -------------------------------------------------------------------------
    // API 2 — PUT /config
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Update brute force configuration",
            description = """
                    Updates the brute force protection settings for the realm.

                    Field rules:
                    - `maxLoginFailures` must be at least 1
                    - `bruteForceStrategy` accepts `MULTIPLE` or `LINEAR` (case-insensitive)
                    - All time fields must be non-negative
                    - `mode` is a read-only computed field — do not include it in the request body

                    The updated configuration is returned in the response.

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Configuration updated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "bruteForceProtected": true,
                                        "permanentLockout": false,
                                        "maxLoginFailures": 5,
                                        "waitIncrementSeconds": 60,
                                        "maxFailureWaitSeconds": 900,
                                        "failureResetTimeSeconds": 43200,
                                        "quickLoginCheckMilliSeconds": 1000,
                                        "minimumQuickLoginWaitSeconds": 60,
                                        "bruteForceStrategy": "MULTIPLE",
                                        "maxSecondaryAuthenticationFailures": 3,
                                        "maxTemporaryLockouts": 0,
                                        "mode": "LOCKOUT_TEMPORARILY"
                                      },
                                      "timestamp": "2026-06-09T05:10:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed — invalid field value",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": false,
                                      "message": "bruteForceStrategy must be MULTIPLE or LINEAR",
                                      "timestamp": "2026-06-09T05:10:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<BruteForceConfigResponse>> updateConfig(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Brute force configuration to apply",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "bruteForceProtected": true,
                                      "permanentLockout": false,
                                      "maxLoginFailures": 5,
                                      "waitIncrementSeconds": 60,
                                      "maxFailureWaitSeconds": 900,
                                      "failureResetTimeSeconds": 43200,
                                      "quickLoginCheckMilliSeconds": 1000,
                                      "minimumQuickLoginWaitSeconds": 60,
                                      "bruteForceStrategy": "MULTIPLE",
                                      "maxSecondaryAuthenticationFailures": 3,
                                      "maxTemporaryLockouts": 0
                                    }
                                    """)
                    )
            )
            @Valid @RequestBody BruteForceConfigRequest request);

    // -------------------------------------------------------------------------
    // API 3 — GET /users/{userId}/status
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Get user brute force status",
            description = """
                    Returns the current brute force status for a specific user.

                    - `locked: true` means the user is currently locked out and cannot log in
                    - `numFailures` is the count of consecutive failed login attempts
                    - `lastFailure` is the timestamp of the most recent failed attempt in ISO 8601 UTC format, or `null` if no failure recorded
                    - `lastIPFailure` is the IP address from which the last failure occurred

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "User brute force status retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                        "locked": true,
                                        "numFailures": 5,
                                        "lastFailure": "2026-06-09T10:33:12.232Z",
                                        "lastIPFailure": "192.168.1.100"
                                      },
                                      "timestamp": "2026-06-09T10:35:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<UserBruteForceStatusResponse>> getUserStatus(
            @Parameter(description = "Keycloak UUID of the user", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable String userId);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /users/{userId}
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Unlock a specific user",
            description = """
                    Clears the brute force lockout for a specific user by their user ID.

                    After this call the user's failed login counter is reset and they can attempt to log in immediately.
                    Calling this endpoint for a user who is not locked succeeds without error.

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "User unlocked successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Brute force lock cleared for user",
                                      "timestamp": "2026-06-09T10:40:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<Void>> unlockUser(
            @Parameter(description = "Keycloak UUID of the user to unlock", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable String userId);

    // -------------------------------------------------------------------------
    // API 5 — DELETE /users
    // -------------------------------------------------------------------------

    @Operation(
            summary = "Unlock all users",
            description = """
                    Clears brute force lockouts for ALL users in the realm at once.

                    This is a bulk emergency operation intended for situations where many users are locked out simultaneously (e.g., after a misconfiguration or an attack).
                    Completes without error even if no users were locked.

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "All users unlocked successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Brute force lock cleared for all users",
                                      "timestamp": "2026-06-09T10:45:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<Void>> unlockAllUsers();

    // -------------------------------------------------------------------------
    // API 6 — GET /users/locked
    // -------------------------------------------------------------------------

    @Operation(
            summary = "List all locked users",
            description = """
                    Returns a paginated list of all users currently locked out due to brute force protection.

                    Only users with an active lockout are included. Returns an empty list (not an error) when no users are locked.

                    Pagination parameters:
                    - `page` — zero-based page number (default: 0)
                    - `size` — number of records per page (default: 20)

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Locked users retrieved successfully",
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
                                            "numFailures": 5,
                                            "lastFailure": "2026-06-09T10:33:12.232Z",
                                            "lastIPFailure": "192.168.1.100"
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
    ResponseEntity<com.era.ums.shared.response.ApiResponse<PagedResponse<LockedUserResponse>>> getLockedUsers(
            @Parameter(description = "Zero-based page number", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);
}
