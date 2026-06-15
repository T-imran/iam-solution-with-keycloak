package com.era.ums.modules.auth.dto;

import com.era.ums.shared.enums.AuthEventType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "A single authentication audit log entry")
@Getter
@Builder
public class AuthAuditLogResponse {

    @Schema(description = "Unique log entry ID", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID id;

    @Schema(description = "Type of authentication event", example = "LOGIN_SUCCESS")
    private AuthEventType eventType;

    @Schema(description = "Username involved in the event", example = "ahmed.khan")
    private String username;

    @Schema(description = "Keycloak user UUID", example = "c36c312d-c5cd-46cc-8ede-794beafa9427")
    private String keycloakUserId;

    @Schema(description = "Client ID used during the event", example = "ums-admin")
    private String clientId;

    @Schema(description = "IP address of the request", example = "10.11.200.25")
    private String ipAddress;

    @Schema(description = "User-Agent header — browser or device info", example = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
    private String userAgent;

    @Schema(description = "Reason for failure. Null for success events.", example = "WRONG_OTP")
    private String failureReason;

    @Schema(description = "UTC timestamp of the event", example = "2026-06-15T04:06:04Z")
    private Instant eventTime;
}
