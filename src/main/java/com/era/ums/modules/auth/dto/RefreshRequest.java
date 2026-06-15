package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Request body for refreshing an access token")
@Getter
@Setter
@NoArgsConstructor
public class RefreshRequest {

    @Schema(description = "The refresh token received from the login or previous refresh response", example = "eyJhbGciOiJIUzI1NiIsInR5...")
    @NotBlank(message = "refresh token is required")
    private String refreshToken;
}
