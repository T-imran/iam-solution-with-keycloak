package com.era.ums.modules.sessions.swagger;

import com.era.ums.modules.sessions.dto.SessionResponse;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "Session Management", description = "Back-office administrative APIs for inspecting active application lifecycles, tracking user logins, and executing forced logouts or token revocations.")
@SecurityRequirement(name = "bearerAuth")
public interface SessionControllerDocs {

    // -------------------------------------------------------------------------
    // API 1 — GET /api/v1/sessions
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List global client sessions",
            description = """
                    Fetches a paginated roster of active user sessions connected to a specific client application.
                    
                    **Behavior Rules:**
                    - If `clientUuid` is missing, an empty paginated content list is returned immediately with a successful status. This allows the administrative interface to load cleanly before a dropdown selection is completed.
                    
                    **Access Rule:** Authorized access restricted to administrative tracking roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Client context session roster compiled successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "sessionId": "4b689a1c-32b4-4ef8-bc23-7fa25ee2df11",
                                            "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                            "username": "ahmed.dhaka",
                                            "ipAddress": "192.168.10.45",
                                            "startedAt": "2026-06-10T03:15:00.000Z",
                                            "lastAccessAt": "2026-06-10T04:10:22.000Z"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-10T04:12:00.105Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or invalid bearer authorization token"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied — Sufficient administrative execution clearance missing")
    })
    ResponseEntity<ApiResponse<PagedResponse<SessionResponse>>> listClientSessions(
            @Parameter(description = "Unique resource identifier UUID of the targeted application client context") @RequestParam(required = false) String clientUuid,
            @Parameter(description = "Zero-indexed pagination block target pointer", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Roster records segment sizing limit boundary configuration", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 2 — GET /api/v1/sessions/users
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List sessions for a targeted user",
            description = """
                    Retrieves all active authentication tokens and device sessions associated with a single user account.
                    Typically invoked from back-office management tables when selecting to inspect a specific user's login state.
                    
                    **Access Rule:** Authorized access restricted to administrative tracking roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Target user session data fetched successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "sessionId": "4b689a1c-32b4-4ef8-bc23-7fa25ee2df11",
                                            "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                            "username": "ahmed.dhaka",
                                            "ipAddress": "192.168.10.45",
                                            "startedAt": "2026-06-10T03:15:00.000Z",
                                            "lastAccessAt": "2026-06-10T04:10:22.000Z"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-10T04:15:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Authorization signature verification failed"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Access denied")
    })
    ResponseEntity<ApiResponse<PagedResponse<SessionResponse>>> listUserSessions(
            @Parameter(description = "Centralized broker identifier UUID of the targeted user account") @RequestParam(required = false) String userId,
            @Parameter(description = "Zero-indexed pagination block target pointer", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Roster records segment sizing limit boundary configuration", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 3 — GET /api/v1/sessions/own
    // -------------------------------------------------------------------------
    @Operation(
            summary = "List current caller's own active sessions",
            description = """
                    Self-service endpoint that extracts the subject token details from the active security context, and lists all running sessions for the caller's own profile.
                    
                    **Access Rule:** Open to any authenticated user profile. No administrative role required.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Caller's personal device sessions listed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "content": [
                                          {
                                            "sessionId": "8f349a7c-11b4-9ef8-aa11-8fa25cc2df99",
                                            "userId": "e231cfdb-b3a0-4c49-957d-c780d774d7f1",
                                            "username": "ahmed.dhaka",
                                            "ipAddress": "103.44.22.10",
                                            "startedAt": "2026-06-10T09:00:00.000Z",
                                            "lastAccessAt": "2026-06-10T10:11:00.000Z"
                                          }
                                        ],
                                        "page": 0,
                                        "size": 20,
                                        "totalElements": 1,
                                        "totalPages": 1,
                                        "last": true
                                      },
                                      "timestamp": "2026-06-10T10:13:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Caller session unauthenticated")
    })
    ResponseEntity<ApiResponse<PagedResponse<SessionResponse>>> listMySessions(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Zero-indexed pagination block target pointer", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Roster records segment sizing limit boundary configuration", example = "20") @RequestParam(defaultValue = "20") int size);

    // -------------------------------------------------------------------------
    // API 4 — DELETE /api/v1/sessions/own/{sessionId}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Terminate one of the current user's own sessions",
            description = """
                    Allows the authenticated user to revoke a specific session from their own account — for example, to log out a device they no longer use or a session they don't recognize.

                    The user ID is read from the JWT, not from the request. The server verifies that the session ID belongs to the caller before terminating it.

                    **Note:** If the session ID does not exist in the caller's active sessions (either it belongs to another user or has already expired), a `403` is returned. This prevents users from probing or terminating other users' sessions.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Session terminated successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Session terminated successfully",
                                      "data": null,
                                      "timestamp": "2026-06-10T10:14:00.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Caller is not authenticated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Session not found or does not belong to the current user")
    })
    ResponseEntity<ApiResponse<String>> terminateOwnSession(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Session ID to terminate", example = "8f349a7c-11b4-9ef8-aa11-8fa25cc2df99", required = true)
            @PathVariable String sessionId);

    // -------------------------------------------------------------------------
    // API 5 — DELETE /api/v1/sessions/{sessionId}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Terminate a specific unique session",
            description = """
                    Revokes an isolated user session grant map using its strict unique session key token.
                    The affected client application connection or browser instance will instantly be forced to re-authenticate on their subsequent network call transaction lifecycle.
                    
                    **Access Rule:** Authorized access restricted to administrative lifecycle management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Isolated session revoked context dropped successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "Session terminated successfully",
                                      "data": null,
                                      "timestamp": "2026-06-10T10:13:30.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target active session unique token reference not found")
    })
    ResponseEntity<ApiResponse<String>> terminateSession(
            @Parameter(description = "Unique platform session transaction registration reference key string", example = "4b689a1c-32b4-4ef8-bc23-7fa25ee2df11", required = true)
            @PathVariable String sessionId);

    // -------------------------------------------------------------------------
    // API 5 — DELETE /api/v1/sessions/users/{userId}
    // -------------------------------------------------------------------------
    @Operation(
            summary = "Force logout for all sessions of a targeted user",
            description = """
                    Performs a bulk administrative session sweep revoking **all** active tokens, cookies, and hardware logins linked to the specified user identifier.
                    This breaks active processing instantly across every device terminal (mobile, desktop, web clients) used by that profile actor.
                    
                    **Access Rule:** Authorized access restricted to administrative lifecycle management roles.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Global identity authentication block completely evicted and wiped",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "message": "All sessions terminated successfully",
                                      "data": null,
                                      "timestamp": "2026-06-10T10:13:45.000Z"
                                    }
                                    """)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Target profile broker user record structure context path reference not found")
    })
    ResponseEntity<ApiResponse<String>> terminateAllUserSessions(
            @Parameter(description = "Centralized broker identifier UUID of the targeted user account context", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable String userId);
}