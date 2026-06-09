package com.era.ums.modules.credential.web;

import com.era.ums.modules.credential.dto.BruteForceConfigRequest;
import com.era.ums.modules.credential.dto.BruteForceConfigResponse;
import com.era.ums.modules.credential.dto.LockedUserResponse;
import com.era.ums.modules.credential.dto.UserBruteForceStatusResponse;
import com.era.ums.modules.credential.service.BruteForceService;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/credentials/brute-force")
public class BruteForceController {

    private final BruteForceService bruteForceService;

    public BruteForceController(BruteForceService bruteForceService) {
        this.bruteForceService = bruteForceService;
    }

    // GET brute force config
    @GetMapping("/config")
    public ResponseEntity<ApiResponse<BruteForceConfigResponse>> getConfig() {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.getConfig()));
    }

    // PUT update brute force config
    @PutMapping("/config")
    public ResponseEntity<ApiResponse<BruteForceConfigResponse>> updateConfig(
            @Valid @RequestBody BruteForceConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.updateConfig(request)));
    }

    // GET brute force status for a specific user
    @GetMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<UserBruteForceStatusResponse>> getUserStatus(
            @PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.getUserStatus(userId)));
    }

    // DELETE (unlock) brute force lock for a specific user
    @DeleteMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<Void>> unlockUser(@PathVariable String userId) {
        bruteForceService.unlockUser(userId);
        return ResponseEntity.ok(ApiResponse.success(null, "Brute force lock cleared for user"));
    }

    // DELETE (unlock) brute force lock for ALL users
    @DeleteMapping("/users")
    public ResponseEntity<ApiResponse<Void>> unlockAllUsers() {
        bruteForceService.unlockAllUsers();
        return ResponseEntity.ok(ApiResponse.success(null, "Brute force lock cleared for all users"));
    }

    // GET all currently brute-force locked users (paginated)
    @GetMapping("/users/locked")
    public ResponseEntity<ApiResponse<PagedResponse<LockedUserResponse>>> getLockedUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.getLockedUsers(page, size)));
    }
}
