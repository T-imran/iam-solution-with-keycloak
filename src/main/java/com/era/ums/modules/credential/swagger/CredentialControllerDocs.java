package com.era.ums.modules.credential.swagger;

import com.era.ums.modules.credential.dto.ResetPasswordRequest;
import com.era.ums.modules.credential.dto.ResetPasswordResponse;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "Credential Management", description = "APIs for managing user credentials. Requires SUPER_ADMIN role.")
@SecurityRequirement(name = "bearerAuth")
public interface CredentialControllerDocs {

    @Operation(
            summary = "Reset user password (admin)",
            description = """
                    Allows a SUPER_ADMIN to reset the password of any user by their user ID.

                    - `password` must be at least 8 characters and must not be blank
                    - `temporary: true` forces the user to change their password on next login
                    - `temporary: false` sets the password permanently with no forced change

                    **Required role:** SUPER_ADMIN
                    """
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Password reset successfully",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": true,
                                      "data": {
                                        "message": "Password reset successfully",
                                        "temporary": false
                                      },
                                      "timestamp": "2026-06-09T06:00:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validation failed — password blank or too short",
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "success": false,
                                      "message": "Password must be at least 8 characters",
                                      "timestamp": "2026-06-09T06:00:00.000Z"
                                    }
                                    """)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Missing or invalid JWT token"),
            @ApiResponse(responseCode = "403", description = "Caller does not have SUPER_ADMIN role"),
            @ApiResponse(responseCode = "404", description = "User not found")
    })
    ResponseEntity<com.era.ums.shared.response.ApiResponse<ResetPasswordResponse>> resetPassword(
            @Parameter(description = "User ID of the target user", example = "e231cfdb-b3a0-4c49-957d-c780d774d7f1", required = true)
            @PathVariable("userId") String keycloakId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "New password details",
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            examples = @ExampleObject(value = """
                                    {
                                      "password": "NewPass@123",
                                      "temporary": false
                                    }
                                    """)
                    )
            )
            @Valid @RequestBody ResetPasswordRequest request);
}
