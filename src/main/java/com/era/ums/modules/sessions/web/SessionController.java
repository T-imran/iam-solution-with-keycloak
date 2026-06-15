package com.era.ums.modules.sessions.web;

import com.era.ums.modules.sessions.dto.SessionResponse;
import com.era.ums.modules.sessions.service.SessionService;
import com.era.ums.modules.sessions.swagger.SessionControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sessions")
public class SessionController implements SessionControllerDocs {


    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    /**
     * Global sessions page — active sessions filtered by client.
     *
     * The frontend loads the client list first (separate API),
     * user picks a client from a dropdown, then this endpoint
     * is called with the selected clientUuid.
     *
     * clientUuid is optional — returns empty when not provided
     * so the page can load before a client is selected.
     *
     * TODO: @PreAuthorize("hasPermission('SESSION_VIEW')")
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<SessionResponse>>> listClientSessions(
            @RequestParam(required = false) String clientUuid,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        sessionService.listClientSessions(clientUuid, page, size)));
    }

    /**
     * Per-user sessions — triggered from three-dot → view sessions on user list page.
     * Returns all active sessions for the given user.
     *
     * TODO: @PreAuthorize("hasPermission('SESSION_VIEW')")
     */
    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PagedResponse<SessionResponse>>> listUserSessions(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {

        return ResponseEntity.ok(
                ApiResponse.success(
                        sessionService.listUserSessions(userId,page,size)));
    }

    /**
     * Current user's own active sessions — reads userId from JWT, no path param needed.
     */
    @GetMapping("/own")
    public ResponseEntity<ApiResponse<PagedResponse<SessionResponse>>> listMySessions(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {

        String userId = jwt.getSubject();
        return ResponseEntity.ok(
                ApiResponse.success(
                        sessionService.listUserSessions(userId, page, size)));
    }

    /**
     * Current user terminates one of their own sessions by session ID.
     * Ownership is verified server-side — a user cannot terminate another user's session.
     */
    @DeleteMapping("/own/{sessionId}")
    public ResponseEntity<ApiResponse<String>> terminateOwnSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionId) {

        String userId = jwt.getSubject();
        sessionService.terminateOwnSession(userId, sessionId);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Session terminated successfully"));
    }

    /**
     * Terminate a single session by session ID.
     * User must re-authenticate after termination.
     *
     * TODO: @PreAuthorize("hasPermission('SESSION_TERMINATE')")
     */
    @DeleteMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<String>> terminateSession(
            @PathVariable String sessionId) {

        sessionService.terminateSession(sessionId);
        return ResponseEntity.ok(
                ApiResponse.success(null, "Session terminated successfully"));
    }

    /**
     * Terminate ALL sessions for a user — forced logout across all devices.
     *
     * TODO: @PreAuthorize("hasPermission('SESSION_TERMINATE')")
     */
    @DeleteMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<String>> terminateAllUserSessions(
            @PathVariable String userId) {

        sessionService.terminateAllUserSessions(userId);
        return ResponseEntity.ok(
                ApiResponse.success(null, "All sessions terminated successfully"));
    }
}
