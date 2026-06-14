package com.era.ums.modules.clients.dto;


import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Schema(description = "Request body to enable or disable a client")
@Getter
@Setter
@AllArgsConstructor
public class ClientUpdateEnabledRequest {

    @Schema(
            description = "Enable or disable the client",
            example = "true"
    )
    @NotNull(message = "enabled flag is required")
    private Boolean enabled;
}
