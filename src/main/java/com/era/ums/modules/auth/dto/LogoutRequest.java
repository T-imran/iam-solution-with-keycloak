package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Request body for revoking a user session")
@Getter
@Setter
@NoArgsConstructor
public class LogoutRequest {

    @Schema(description = "The refresh token to revoke. After logout, this token can no longer be used to issue new access tokens.", example = "eyJhbGciOiJIUzI1NiIsInR5...")
    @NotBlank(message = "refresh token is required")
    private String refreshToken;
}
