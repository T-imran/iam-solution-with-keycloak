package com.era.ums.modules.consent.dto;

import lombok.Getter;

/**
 * Result of revoking all users' consents for a single client.
 */
@Getter
public class RevokeAllConsentsResponse {

    private final String message;
    private final int revokedCount;

    public RevokeAllConsentsResponse(String message, int revokedCount) {
        this.message = message;
        this.revokedCount = revokedCount;
    }
}
