package com.era.ums.modules.consent.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * A user paired with all the consents they have granted.
 * Returned by the "all users with their consents" API.
 */
@Getter
@Builder
public class UserConsentsResponse {

    private String userId;
    private String username;
    private String email;
    private List<ConsentResponse> consents;
}
