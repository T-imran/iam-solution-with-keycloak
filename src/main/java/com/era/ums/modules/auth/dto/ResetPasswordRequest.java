package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "Request body for resetting a temporary (admin-assigned) password on first login")
@Getter
@Setter
@NoArgsConstructor
public class ResetPasswordRequest {

    @Schema(description = "The user's login username", example = "ahmed.khan")
    @NotBlank(message = "username is required")
    private String username;

    @Schema(description = "The temporary password provided by the admin when the account was created", example = "Temp@1234")
    @NotBlank(message = "temporaryPassword is required")
    private String temporaryPassword;

    @Schema(description = "The new permanent password the user wants to set", example = "NewSecure@9876")
    @NotBlank(message = "newPassword is required")
    private String newPassword;
}
