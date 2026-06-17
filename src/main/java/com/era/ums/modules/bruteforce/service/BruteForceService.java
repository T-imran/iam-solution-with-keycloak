package com.era.ums.modules.bruteforce.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.bruteforce.dto.BruteForceConfigRequest;
import com.era.ums.modules.bruteforce.dto.BruteForceConfigResponse;
import com.era.ums.modules.bruteforce.dto.LockedUserResponse;
import com.era.ums.modules.bruteforce.dto.UserBruteForceStatusResponse;
import com.era.ums.shared.auth.RoleValidator;
import com.era.ums.shared.response.PagedResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class BruteForceService {

    private final KeycloakSyncService keycloakSyncService;
    private final RoleValidator roleValidator;

    public BruteForceService(KeycloakSyncService keycloakSyncService, RoleValidator roleValidator) {
        this.keycloakSyncService = keycloakSyncService;
        this.roleValidator = roleValidator;
    }

    public BruteForceConfigResponse getConfig() {
        roleValidator.requireAdminAccess();
        Map<String, Object> realm = keycloakSyncService.getBruteForceConfig();
        return mapToConfigResponse(realm);
    }

    public BruteForceConfigResponse updateConfig(BruteForceConfigRequest request) {
        roleValidator.requireAdminAccess();

        Map<String, Object> payload = new HashMap<>();
        payload.put("bruteForceProtected", request.isBruteForceProtected());
        payload.put("permanentLockout", request.isPermanentLockout());
        payload.put("failureFactor", request.getMaxLoginFailures());
        payload.put("waitIncrementSeconds", request.getWaitIncrementSeconds());
        payload.put("maxFailureWaitSeconds", request.getMaxFailureWaitSeconds());
        payload.put("maxDeltaTimeSeconds", request.getFailureResetTimeSeconds());
        payload.put("quickLoginCheckMilliSeconds", request.getQuickLoginCheckMilliSeconds());
        payload.put("minimumQuickLoginWaitSeconds", request.getMinimumQuickLoginWaitSeconds());
        payload.put("bruteForceStrategy", request.getBruteForceStrategy().toUpperCase());
        payload.put("maxSecondaryAuthFailures", request.getMaxSecondaryAuthenticationFailures());
        payload.put("maxTemporaryLockouts", request.getMaxTemporaryLockouts());

        keycloakSyncService.updateBruteForceConfig(payload);
        log.info("Brute force config updated");

        return mapToConfigResponse(keycloakSyncService.getBruteForceConfig());
    }

    public UserBruteForceStatusResponse getUserStatus(String userId) {
        roleValidator.requireAdminAccess();
        Map<String, Object> status = keycloakSyncService.getUserBruteForceStatus(userId);
        return mapToUserStatus(userId, status);
    }

    public void unlockUser(String userId) {
        roleValidator.requireAdminAccess();
        keycloakSyncService.clearUserBruteForce(userId);
        log.info("Brute force lock cleared for user: {}", userId);
    }

    public void unlockAllUsers() {
        roleValidator.requireAdminAccess();
        keycloakSyncService.clearAllBruteForce();
        log.info("Brute force lock cleared for all users");
    }

    public PagedResponse<LockedUserResponse> getLockedUsers(int page, int size) {
        roleValidator.requireAdminAccess();

        List<KeycloakUserRepresentation> allUsers = keycloakSyncService.listAllUsers();

        List<LockedUserResponse> locked = allUsers.stream()
                .map(user -> {
                    Map<String, Object> status = keycloakSyncService.getUserBruteForceStatus(user.getId());
                    if (Boolean.TRUE.equals(status.get("disabled"))) {
                        return LockedUserResponse.builder()
                                .userId(user.getId())
                                .username(user.getUsername())
                                .email(user.getEmail())
                                .numFailures(toInt(status.get("numFailures")))
                                .lastFailure(formatTimestamp(toLong(status.get("lastFailure"))))
                                .lastIPFailure(toStr(status.get("lastIPFailure")))
                                .build();
                    }
                    return null;
                })
                .filter(u -> u != null)
                .toList();

        int totalElements = locked.size();
        int fromIndex = Math.min(page * size, totalElements);
        int toIndex = Math.min(fromIndex + size, totalElements);
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;

        return PagedResponse.<LockedUserResponse>builder()
                .content(locked.subList(fromIndex, toIndex))
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(toIndex >= totalElements)
                .build();
    }

    private BruteForceConfigResponse mapToConfigResponse(Map<String, Object> realm) {
        return BruteForceConfigResponse.builder()
                .bruteForceProtected(toBool(realm.get("bruteForceProtected")))
                .permanentLockout(toBool(realm.get("permanentLockout")))
                .maxLoginFailures(toInt(realm.get("failureFactor")))
                .waitIncrementSeconds(toInt(realm.get("waitIncrementSeconds")))
                .maxFailureWaitSeconds(toInt(realm.get("maxFailureWaitSeconds")))
                .failureResetTimeSeconds(toInt(realm.get("maxDeltaTimeSeconds")))
                .quickLoginCheckMilliSeconds(toLong(realm.get("quickLoginCheckMilliSeconds")))
                .minimumQuickLoginWaitSeconds(toInt(realm.get("minimumQuickLoginWaitSeconds")))
                .bruteForceStrategy(toStr(realm.get("bruteForceStrategy")))
                .maxSecondaryAuthenticationFailures(toInt(realm.get("maxSecondaryAuthFailures")))
                .maxTemporaryLockouts(toInt(realm.get("maxTemporaryLockouts")))
                .build();
    }

    private UserBruteForceStatusResponse mapToUserStatus(String userId, Map<String, Object> status) {
        return UserBruteForceStatusResponse.builder()
                .userId(userId)
                .locked(toBool(status.get("disabled")))
                .numFailures(toInt(status.get("numFailures")))
                .lastFailure(formatTimestamp(toLong(status.get("lastFailure"))))
                .lastIPFailure(toStr(status.get("lastIPFailure")))
                .build();
    }

    private boolean toBool(Object value) {
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return Boolean.parseBoolean(s);
        return false;
    }

    private int toInt(Object value) {
        if (value instanceof Integer i) return i;
        if (value instanceof Number n) return n.intValue();
        if (value instanceof String s) return Integer.parseInt(s);
        return 0;
    }

    private long toLong(Object value) {
        if (value instanceof Long l) return l;
        if (value instanceof Number n) return n.longValue();
        if (value instanceof String s) return Long.parseLong(s);
        return 0L;
    }

    private String toStr(Object value) {
        return value == null ? null : value.toString();
    }

    private String formatTimestamp(long millis) {
        if (millis == 0) return null;
        return Instant.ofEpochMilli(millis).toString();
    }
}
