package com.era.ums.modules.credential.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LockedUserResponse {

    private String userId;
    private String username;
    private String email;
    private int numFailures;
    private String lastFailure;
    private String lastIPFailure;
}
