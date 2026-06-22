package com.era.ums.modules.bruteforce.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class BruteForceConfigRequest {

    private boolean bruteForceProtected;
    private boolean permanentLockout;

    @Min(value = 1, message = "maxLoginFailures must be at least 1")
    private int maxLoginFailures;

    @Min(value = 0, message = "waitIncrementSeconds must be non-negative")
    private int waitIncrementSeconds;

    @Min(value = 0, message = "maxFailureWaitSeconds must be non-negative")
    private int maxFailureWaitSeconds;

    @Min(value = 0, message = "failureResetTimeSeconds must be non-negative")
    private int failureResetTimeSeconds;

    @Min(value = 0, message = "quickLoginCheckMilliSeconds must be non-negative")
    private long quickLoginCheckMilliSeconds;

    @Min(value = 0, message = "minimumQuickLoginWaitSeconds must be non-negative")
    private int minimumQuickLoginWaitSeconds;

    @Pattern(regexp = "(?i)^(MULTIPLE|LINEAR)$", message = "bruteForceStrategy must be MULTIPLE or LINEAR")
    private String bruteForceStrategy;

    @Min(value = 0, message = "maxSecondaryAuthenticationFailures must be non-negative")
    private int maxSecondaryAuthenticationFailures;

    @Min(value = 0, message = "maxTemporaryLockouts must be non-negative")
    private int maxTemporaryLockouts;
}
