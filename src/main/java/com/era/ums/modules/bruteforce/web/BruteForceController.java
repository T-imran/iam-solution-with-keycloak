package com.era.ums.modules.bruteforce.web;

import com.era.ums.modules.bruteforce.dto.BruteForceConfigRequest;
import com.era.ums.modules.bruteforce.dto.BruteForceConfigResponse;
import com.era.ums.modules.bruteforce.dto.LockedUserResponse;
import com.era.ums.modules.bruteforce.dto.UserBruteForceStatusResponse;
import com.era.ums.modules.bruteforce.service.BruteForceService;
import com.era.ums.modules.bruteforce.swagger.BruteForceControllerDocs;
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
@RequestMapping("/api/v1/brute-force")
public class BruteForceController implements BruteForceControllerDocs {

    private final BruteForceService bruteForceService;

    public BruteForceController(BruteForceService bruteForceService) {
        this.bruteForceService = bruteForceService;
    }

    //Get realm brute force configuration
    @GetMapping("/config")
    public ResponseEntity<ApiResponse<BruteForceConfigResponse>> getConfig() {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.getConfig()));
    }

    //Update realm brute force configuration
    @PutMapping("/config")
    public ResponseEntity<ApiResponse<BruteForceConfigResponse>> updateConfig(
            @Valid @RequestBody BruteForceConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.updateConfig(request)));
    }

    //Get brute force lockout status for a specific user
    @GetMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<UserBruteForceStatusResponse>> getUserStatus(
            @PathVariable String userId) {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.getUserStatus(userId)));
    }

    //Clear brute force lock for a specific user
    @DeleteMapping("/users/{userId}/unlock")
    public ResponseEntity<ApiResponse<Void>> unlockUser(@PathVariable String userId) {
        bruteForceService.unlockUser(userId);
        return ResponseEntity.ok(ApiResponse.success(null, "Brute force lock cleared for user"));
    }

    //Clear brute force lock for all users in the realm
    @DeleteMapping("/users/unlock")
    public ResponseEntity<ApiResponse<Void>> unlockAllUsers() {
        bruteForceService.unlockAllUsers();
        return ResponseEntity.ok(ApiResponse.success(null, "Brute force lock cleared for all users"));
    }

    //List all currently locked users (paginated)
    @GetMapping("/users/locked")
    public ResponseEntity<ApiResponse<PagedResponse<LockedUserResponse>>> getLockedUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(bruteForceService.getLockedUsers(page, size)));
    }
}
