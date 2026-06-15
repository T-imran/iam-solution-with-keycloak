package com.era.ums.modules.auth.swagger;

import com.era.ums.modules.auth.dto.ChangePasswordRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "Password Management", description = "Self-service password change for authenticated users.")
@SecurityRequirement(name = "bearerAuth")
public interface ChangePasswordControllerDocs {

    @Operation(
            summary = "Change password",
            description = """
                    Allows an authenticated user to change their own password.

                    - `currentPassword` must match the user's existing password
                    - `newPassword` must be at least 8 characters
                    - `confirmPassword` must match `newPassword`

                    The current password is validated against Keycloak, then the new password is
                    applied. The user is identified from the Bearer token — no user id is sent in the body.

                    **Required:** Valid Bearer token in the `Authorization` header.
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Password changed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": "Password changed successfully",
                                      "timestamp": "2026-06-11T06:00:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "New password and confirm password do not match, or password too short",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": false,
                                      "message": "New password and confirm password do not match",
                                      "timestamp": "2026-06-11T06:00:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Current password is incorrect or token is invalid / expired"),
            @ApiResponse(responseCode = "403", description = "Token is missing")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<String>> changePassword(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Password change details",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "currentPassword": "OldPass@123",
                                      "newPassword": "NewPass@123",
                                      "confirmPassword": "NewPass@123"
                                    }
                                    """)
                    )
            )
            @Valid @RequestBody ChangePasswordRequest request);
}
