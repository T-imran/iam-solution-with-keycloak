package com.era.ums.modules.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Schema(description = "Profile of the currently authenticated user, extracted from the JWT")
@Getter
@Builder
public class CurrentUserResponse {

    @Schema(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d")
    private String id;

    @Schema(description = "User's login username", example = "ahmed.khan")
    private String username;

    @Schema(description = "User's email address", example = "ahmed.khan@era.com")
    private String email;

    @Schema(description = "User's first name", example = "Ahmed")
    private String firstName;

    @Schema(description = "User's last name", example = "Khan")
    private String lastName;

    @Schema(description = "Whether the account is currently active", example = "true")
    private Boolean isActive;

    @Schema(description = "Account creation timestamp in UTC", example = "2026-06-08T22:03:27.467Z")
    private Instant createdAt;
}
