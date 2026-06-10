package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class LoginRequest {

    @Schema(example = "ums-admin")
    @NotBlank(message = "clientId is required")
    private String clientId;

    @Schema(example = "super-admin")
    @NotBlank(message = "username is required")
    private String username;

    @Schema(example = "super-admin")
    @NotBlank(message = "password is required")
    private String password;
}
