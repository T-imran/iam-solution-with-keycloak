package com.era.ums.modules.users.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserBruteForceStatus {
    private Integer numFailures;
    private Boolean disabled;
    private String lastIPFailure;
    private Long lastFailure;
}
