package com.era.ums.modules.clients.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Schema(description = "Response representing a client registered in UMS (backed by Keycloak)")
@Getter
@Setter
@Builder
public class ClientResponse {

    @Schema(description = "Keycloak internal UUID", example = "c1a2b3d4-....")
    private String id;

    @Schema(description = "Client identifier", example = "ums-ui")
    private String clientId;

    @Schema(description = "Client display name", example = "UMS Frontend")
    private String name;

    @Schema(description = "Client description", example = "UMS browser application")
    private String description;

    @Schema(description = "Client type (SERVICE or WEB_APP)", example = "WEB_APP")
    private ClientType type;

    @Schema(description = "Whether client is enabled")
    private Boolean enabled;
}
