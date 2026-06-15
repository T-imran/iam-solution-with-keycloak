package com.era.ums.modules.users.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Schema(description = "User account details returned by the API")
@Getter
@Builder
public class UserResponse {

    @Schema(description = "Keycloak user UUID", example = "071af8b2-02b9-47b1-aad0-2a3dc646224d")
    private String id;

    @Schema(description = "Unique login username", example = "ahmed.khan")
    private String username;

    @Schema(description = "User's email address", example = "ahmed.khan@era.com")
    private String email;

    @Schema(description = "Whether the user's email has been verified in Keycloak", example = "true")
    private Boolean emailVerified;

    @Schema(description = "User's first name", example = "Ahmed")
    private String firstName;

    @Schema(description = "User's last name", example = "Khan")
    private String lastName;

    @Schema(description = "User's mobile number", example = "01813484333")
    private String mobileNumber;

    @Schema(description = "Whether the account is active. Inactive users cannot log in.", example = "true")
    private Boolean isActive;

    @Schema(description = "Whether the user must change their password on next login. True for all newly created users.", example = "false")
    private Boolean forceChangePassword;

    @Schema(description = "Account creation timestamp in UTC", example = "2026-06-08T22:03:27.467Z")
    private Instant createdAt;

    @Schema(description = "Brute force lockout status from Keycloak. Null if the brute force API is unavailable.")
    private UserBruteForceStatus bruteForceStatus;
}
