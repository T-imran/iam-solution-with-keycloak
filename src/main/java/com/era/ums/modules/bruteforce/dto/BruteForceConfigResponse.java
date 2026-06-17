package com.era.ums.modules.bruteforce.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BruteForceConfigResponse {

    private boolean bruteForceProtected;
    private boolean permanentLockout;
    private int maxLoginFailures;
    private int waitIncrementSeconds;
    private int maxFailureWaitSeconds;
    private int failureResetTimeSeconds;
    private long quickLoginCheckMilliSeconds;
    private int minimumQuickLoginWaitSeconds;
    private String bruteForceStrategy;
    private int maxSecondaryAuthenticationFailures;
    private int maxTemporaryLockouts;

    // Derived from bruteForceProtected + permanentLockout + maxTemporaryLockouts
    public String getMode() {
        if (!bruteForceProtected) return "DISABLED";
        if (!permanentLockout)    return "LOCKOUT_TEMPORARILY";
        if (maxTemporaryLockouts > 0) return "LOCKOUT_PERMANENTLY_AFTER_TEMPORARY";
        return "LOCKOUT_PERMANENTLY";
    }
}
