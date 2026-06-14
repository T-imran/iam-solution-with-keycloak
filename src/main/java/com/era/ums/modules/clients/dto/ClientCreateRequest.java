package com.era.ums.modules.clients.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Schema(description = "Request body for creating a new client in UMS (backed by Keycloak)")
@Getter
@Setter
@AllArgsConstructor
public class ClientCreateRequest {

    @Schema(
            description = "Unique client identifier (Keycloak clientId)",
            example = "ums-ui"
    )
    @NotBlank(message = "clientId is required")
    private String clientId;

    @Schema(
            description = "Human-readable client name",
            example = "UMS Frontend"
    )
    @NotBlank(message = "name is required")
    private String name;

    @Schema(
            description = "Optional description for the client",
            example = "UMS browser application"
    )
    private String description;

    @Schema(
            description = "Client type determines Keycloak configuration template",
            example = "WEB_APP or SERVICE"
    )
    @NotNull(message = "type is required")
    private ClientType type;
}