package com.era.ums.modules.users.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Schema(description = "Brute force lockout status for a user, sourced from Keycloak")
@Getter
@Builder
public class UserBruteForceStatus {

    @Schema(description = "Number of consecutive failed login attempts since the last successful login or unlock", example = "3")
    private Integer numFailures;

    @Schema(description = "Whether the user is currently temporarily locked out due to too many failed attempts. An admin can unlock via the Brute Force API.", example = "false")
    private Boolean disabled;

    @Schema(description = "IP address of the last failed login attempt. Returns 'n/a' if no failure has occurred.", example = "192.168.1.10")
    private String lastIPFailure;

    @Schema(description = "Epoch timestamp (milliseconds) of the last failed login attempt. Returns 0 if no failure has occurred.", example = "1749420207467")
    private Long lastFailure;
}
