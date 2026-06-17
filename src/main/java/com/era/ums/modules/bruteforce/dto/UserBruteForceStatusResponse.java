package com.era.ums.modules.bruteforce.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserBruteForceStatusResponse {

    private String userId;
    private boolean locked;
    private int numFailures;
    private String lastFailure;
    private String lastIPFailure;
}
