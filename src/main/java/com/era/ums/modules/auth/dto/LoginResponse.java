package com.era.ums.modules.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Schema(description = "Login response. If requiresPasswordReset is true, token will be null — redirect the user to the reset-password screen.")
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LoginResponse {

    @Schema(description = "True if the user has a temporary password and must change it before accessing the system", example = "false")
    private boolean requiresPasswordReset;

    @Schema(description = "Issued tokens. Null when requiresPasswordReset is true.")
    private TokenResponse token;

    @Schema(description = "Authenticated username", example = "ahmed.khan")
    private String username;

    @Schema(description = "Client ID used for login", example = "ums-admin")
    private String clientId;
}
