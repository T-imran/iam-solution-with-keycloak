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

@Tag(name = "User Management", description = "Back-office administrative APIs for configuring identity provisions, user registrations, profiles, and state controls.")
@SecurityRequirement(name = "bearerAuth")
public interface UserControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — POST /api/v1/users
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Create back-office user identity",
            description = """
                    Registers a unique user profile inside the centralized identity broker system.
                    
                    **Validation & Field Scoping:**
                    - Key profile identifiers such as username and primary email configuration must be valid.
                    - Newly initialized system roles can optionally be passed to sync structural permissions immediately.
                    
                    **Access Rule:** Restricted to administrative management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "User account provisioned and synchronized successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "User created successfully",
                                      "data": {
                                        "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                        "username": "ahmed.dhaka",
                                        "email": "ahmed@era.com",
                                        "enabled": true,
                                        "emailVerified": true,
                                        "attributes": {
                                          "branch_code": ["010"]
                                        },
                                        "createdAt": "2026-06-09T16:22:11Z"
                                      },
                                      "timestamp": "2026-06-09T16:22:11.412Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid payload constraints or identity attribute uniqueness conflict"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or invalid bearer authorization token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied — Sufficient administrative execution clearance missing")
    })
    ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/users
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Filter and list user rosters",
            description = """
                    Fetches a paginated summary roster of system accounts using composite contextual filters.
                    
                    **Filter Rules:**
                    - Providing `search` scans fuzzy structural metadata fields across configurations.
                    - Specific filters like `username` or `email` evaluate precise profile values.
                    
                    **Access Rule:** Restricted to administrative management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Paginated users list returned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                            "username": "ahmed.dhaka",
                                            "email": "ahmed@era.com",
                                            "enabled": true,
                                            "emailVerified": true,
                                            "attributes": {
                                              "branch_code": ["010"]
                                            },
                                            "createdAt": "2026-06-09T16:22:11Z"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-09T16:25:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authorization signature verification failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied")
    })
    ResponseEntity<ApiResponse<PagedResponse<UserResponse>>> listUsers(
            @Parameter(description = "Fuzzy keyword for global cross-attribute profile lookup") @RequestParam(required = false) String search,
            @Parameter(description = "Explicit filter check for targeted username field matching") @RequestParam(required = false) String username,
            @Parameter(description = "Explicit filter check for precise account email matching") @RequestParam(required = false) String email,
            @Parameter(description = "Zero-indexed pagination block target pointer", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Roster records segment sizing limit boundary configuration", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/users/suggest-password
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Generate randomized policy password suggestion",
            description = """
                    Utility calculation logic providing an optimized, randomly compiled credentials text string.
                    Returned plain string fulfills security configuration criteria (length, character classes, entropy).
                    
                    **Access Rule:** Restricted to administrative management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Password recommendation built successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": "kX7$mP9#qZ2!vW",
                                      "timestamp": "2026-06-09T16:28:44.102Z"
                                    }
                                    """)
                    )
            )
    })
    ResponseEntity<ApiResponse<String>> suggestPassword();

    // -------------------------------------------------------------------------
    // API 4 — GET /api/v1/users/{userID}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Get single user account record details",
            description = """
                    Inspects and yields the definitive snapshot model configuration for a single targeted user entity profile identifier.
                    
                    **Access Rule:** Restricted to administrative management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Identified profile record fetched successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                        "username": "ahmed.dhaka",
                                        "email": "ahmed@era.com",
                                        "enabled": true,
                                        "emailVerified": true,
                                        "attributes": {
                                          "branch_code": ["010"]
                                        },
                                        "createdAt": "2026-06-09T16:22:11Z"
                                      },
                                      "timestamp": "2026-06-09T16:30:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target identity allocation path key context mapping resource not found")
    })
    ResponseEntity<ApiResponse<UserResponse>> getSingleUser(
            @Parameter(description = "Primary underlying database or provider configuration lookup identity string reference key", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable String userID);

    // -------------------------------------------------------------------------
    // API 5 — PATCH /api/v1/users/{userID}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Patch modify explicit identity profile variables",
            description = """
                    Executes non-destructive model attribute updates inside an identified record structure context block.
                    Null fields received on target request elements parameters are safely disregarded to ensure delta preservation values remain unaltered.
                    
                    **Access Rule:** Restricted to administrative management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "User attributes mutated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "User updated successfully",
                                      "data": {
                                        "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                        "username": "ahmed.dhaka",
                                        "email": "ahmed.updated@era.com",
                                        "enabled": true,
                                        "emailVerified": true,
                                        "attributes": {
                                          "branch_code": ["020"]
                                        },
                                        "createdAt": "2026-06-09T16:22:11Z"
                                      },
                                      "timestamp": "2026-06-09T16:35:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Profile modification data payload structural validation constraints execution failure")
    })
    ResponseEntity<ApiResponse<UserResponse>> patchUser(
            @Parameter(description = "Target identification directory string key", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable String userID,
            @RequestBody UpdateUserRequest request);

    // -------------------------------------------------------------------------
    // API 6 — PATCH /api/v1/users/{userID}/status
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Modify user profile lifecycle enabling flags state",
            description = """
                    Performs isolated mutations directly evaluating profile usability lifecycles.
                    Flipping `enabled: false` cleanly cuts token request grants processing contexts globally without deleting baseline metadata.
                    
                    **Access Rule:** Restricted to administrative management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Lifecycle operational flag changed status seamlessly",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "User disabled successfully",
                                      "data": null,
                                      "timestamp": "2026-06-09T16:40:00.000Z"
                                    }
                                    """)
                    )
            )
    })
    ResponseEntity<ApiResponse<String>> updateUserStatus(
            @Parameter(description = "Target identification directory string key", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable("userID") String keycloakId, // Explicitly corrected binding route target element link context parameters mappings
            @Valid @RequestBody UpdateUserStatusRequest request);
}