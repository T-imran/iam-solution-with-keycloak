package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Login credentials")
@Getter
@Setter
@NoArgsConstructor
public class LoginRequest {

    @Schema(description = "Keycloak client ID the user is logging into", example = "ums-admin")
    @NotBlank(message = "clientId is required")
    private String clientId;

    @Schema(description = "User's login username", example = "super-admin")
    @NotBlank(message = "username is required")
    private String username;

    @Schema(description = "User's password", example = "super-admin")
    @NotBlank(message = "password is required")
    private String password;
}
