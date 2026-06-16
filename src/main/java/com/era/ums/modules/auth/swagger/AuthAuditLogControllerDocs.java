package com.era.ums.modules.auth.swagger;

import com.era.ums.modules.auth.dto.AuthAuditLogResponse;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Tag(name = "Auth Audit Log", description = "Authentication event history — SUPER_ADMIN only")
@SecurityRequirement(name = "bearerAuth")
public interface AuthAuditLogControllerDocs {

    @Operation(
            summary = "Get authentication audit logs",
            description = """
                    Returns a paginated list of authentication audit log entries, newest first.
                    All filter parameters are optional — omit them to get the latest events.
                    - **eventType**: filter to a specific event type (e.g. LOGIN_FAILED, LOGOUT)
                    - **username**: partial, case-insensitive username match
                    - **fromDate** / **toDate**: inclusive date range (ISO-8601, e.g. 2026-06-01)

                    Requires SUPER_ADMIN role.
                    """
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Audit log entries returned",
                    content = @Content(schema = @Schema(implementation = PagedResponse.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "Missing or invalid JWT"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
                    description = "Caller does not have SUPER_ADMIN role")
    })
    ResponseEntity<ApiResponse<PagedResponse<AuthAuditLogResponse>>> getAuthAuditLogs(
            @Parameter(description = "Filter by event type", example = "LOGIN_FAILED")
            @RequestParam(required = false) AuthEventType eventType,

            @Parameter(description = "Partial, case-insensitive username match", example = "ahmed")
            @RequestParam(required = false) String username,

            @Parameter(description = "Start of date range (inclusive), ISO-8601 date", example = "2026-06-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,

            @Parameter(description = "End of date range (inclusive), ISO-8601 date", example = "2026-06-15")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,

            @Parameter(description = "Page number (0-based)", example = "0")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size", example = "20")
            @RequestParam(defaultValue = "20") int size
    );
}
