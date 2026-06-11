package com.era.ums.modules.users.swagger;

import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserStatusRequest;
import com.era.ums.modules.users.dto.UserResponse;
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

@Tag(name = "User Management", description = "Admin APIs for creating and managing user accounts. All operations are backed by Keycloak — there is no local user table.")
@SecurityRequirement(name = "bearerAuth")
public interface UserControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/users
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Create a new user",
            description = """
                    Creates a new user account in Keycloak. A secure temporary password is auto-generated
                    and assigned — the user must change it on first login.

                    **Notes:**
                    - `username`, `email`, and `mobileNumber` must be unique across all users.
                    - `forceChangePassword` will always be `true` for newly created users.
                    - The temporary password is not returned in the response. Share it with the user through a secure channel.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "User created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "User created successfully",
                                      "data": {
                                        "id": "071af8b2-02b9-47b1-aad0-2a3dc646224d",
                                        "username": "ahmed.khan",
                                        "email": "ahmed.khan@era.com",
                                        "emailVerified": false,
                                        "firstName": "Ahmed",
                                        "lastName": "Khan",
                                        "mobileNumber": "01813484333",
                                        "isActive": true,
                                        "forceChangePassword": true,
                                        "createdAt": "2026-06-09T10:00:00.000Z",
                                        "bruteForceStatus": null
                                      },
                                      "timestamp": "2026-06-09T10:00:00.412Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed or username/email/mobile already exists"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/users
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List users",
            description = """
                    Returns a paginated list of users. Supports filtering by name, username, or email.

                    **Filter behaviour:**
                    - `search` does a fuzzy match across first name, last name, username, and email.
                    - `username` and `email` are exact-match filters.
                    - Filters can be combined.

                    **Notes:**
                    - `bruteForceStatus` shows the user's current login failure state from Keycloak.
                      `disabled: true` means the user is temporarily locked due to too many failed attempts.
                    - `forceChangePassword: true` means the user has not yet changed their temporary password.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User list returned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "id": "071af8b2-02b9-47b1-aad0-2a3dc646224d",
                                            "username": "ahmed.khan",
                                            "email": "ahmed.khan@era.com",
                                            "emailVerified": true,
                                            "firstName": "Ahmed",
                                            "lastName": "Khan",
                                            "mobileNumber": "01813484333",
                                            "isActive": true,
                                            "forceChangePassword": false,
                                            "createdAt": "2026-06-08T22:03:27.467Z",
                                            "bruteForceStatus": {
                                              "numFailures": 0,
                                              "disabled": false,
                                              "lastIPFailure": "n/a",
                                              "lastFailure": 0
                                            }
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-09T10:05:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Insufficient permissions")
    })
    ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> listUsers(
            @Parameter(description = "Fuzzy search across first name, last name, username, and email") @RequestParam(required = false) String search,
            @Parameter(description = "Exact username match") @RequestParam(required = false) String username,
            @Parameter(description = "Exact email match") @RequestParam(required = false) String email,
            @Parameter(description = "Page number, zero-based", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of records per page", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/users/suggest-password
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Generate a suggested password",
            description = """
                    Returns a randomly generated password that satisfies common password policy requirements
                    (minimum 12 characters, uppercase, lowercase, digit, special character).

                    **Note:** This is a helper for the admin UI to prefill the password field when creating a user.
                    The returned password is not stored anywhere — it is only returned in this response.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Suggested password generated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": "kX7$mP9#qZ2!vW",
                                      "timestamp": "2026-06-09T10:10:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token")
    })
    ResponseEntity<ApiResponse<String>> suggestPassword();

    // -------------------------------------------------------------------------
    // API 4 — GET /api/v1/users/{userID}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Get user details",
            description = """
                    Returns the full profile of a single user by their Keycloak user ID.

                    **Notes:**
                    - `bruteForceStatus.disabled: true` means the user is currently locked out due to repeated failed login attempts.
                      An admin can unlock the user via the Brute Force API.
                    - `bruteForceStatus.numFailures` resets to 0 after the lockout duration expires or after a manual unlock.
                    - `forceChangePassword: true` means the user still has a temporary password and has not logged in yet.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User details returned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "id": "071af8b2-02b9-47b1-aad0-2a3dc646224d",
                                        "username": "ahmed.khan",
                                        "email": "ahmed.khan@era.com",
                                        "emailVerified": true,
                                        "firstName": "Ahmed",
                                        "lastName": "Khan",
                                        "mobileNumber": "01813484333",
                                        "isActive": true,
                                        "forceChangePassword": false,
                                        "createdAt": "2026-06-08T22:03:27.467Z",
                                        "bruteForceStatus": {
                                          "numFailures": 0,
                                          "disabled": false,
                                          "lastIPFailure": "192.168.1.10",
                                          "lastFailure": 1749420207467
                                        }
                                      },
                                      "timestamp": "2026-06-09T10:15:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    ResponseEntity<ApiResponse<UserResponse>> getSingleUser(
            @Parameter(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d", required = true)
            @PathVariable String userID);

    // -------------------------------------------------------------------------
    // API 5 — PATCH /api/v1/users/{userID}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Update user profile",
            description = """
                    Partially updates a user's profile. Only fields included in the request body are updated —
                    omitted fields are left unchanged.

                    **Notes:**
                    - At least one field must be provided.
                    - `username`, `email`, and `mobileNumber` are validated for uniqueness before saving.
                    - `password` cannot be changed through this endpoint. Use the credential reset API instead.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User profile updated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "User updated successfully",
                                      "data": {
                                        "id": "071af8b2-02b9-47b1-aad0-2a3dc646224d",
                                        "username": "ahmed.khan",
                                        "email": "ahmed.updated@era.com",
                                        "emailVerified": true,
                                        "firstName": "Ahmed",
                                        "lastName": "Khan",
                                        "mobileNumber": "01813484333",
                                        "isActive": true,
                                        "forceChangePassword": false,
                                        "createdAt": "2026-06-08T22:03:27.467Z",
                                        "bruteForceStatus": {
                                          "numFailures": 0,
                                          "disabled": false,
                                          "lastIPFailure": "n/a",
                                          "lastFailure": 0
                                        }
                                      },
                                      "timestamp": "2026-06-09T10:20:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "No fields provided, or username/email/mobile already taken by another user"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    ResponseEntity<ApiResponse<UserResponse>> patchUser(
            @Parameter(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d", required = true)
            @PathVariable String userID,
            @RequestBody UpdateUserRequest request);

    // -------------------------------------------------------------------------
    // API 6 — PATCH /api/v1/users/{userID}/status
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Enable or disable a user account",
            description = """
                    Activates or deactivates a user account. A disabled user cannot log in or obtain tokens.

                    **Notes:**
                    - Disabling a user does **not** delete the account or revoke existing active sessions.
                      Active sessions will expire naturally unless revoked separately via the Sessions API.
                    - Re-enabling restores full login access immediately.
                    - Returns `400` if the user is already in the requested state.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User status updated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "User disabled successfully",
                                      "data": null,
                                      "timestamp": "2026-06-09T10:25:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "User is already in the requested state"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or expired bearer token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "User not found")
    })
    ResponseEntity<ApiResponse<String>> updateUserStatus(
            @Parameter(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d", required = true)
            @PathVariable("userID") String keycloakId,
            @Valid @RequestBody UpdateUserStatusRequest request);
}
