package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.ChangePasswordRequest;
import com.era.ums.modules.auth.service.ChangePasswordService;
import com.era.ums.modules.auth.swagger.ChangePasswordControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class ChangePasswordController implements ChangePasswordControllerDocs {

    private final ChangePasswordService changePasswordService;

    public ChangePasswordController(ChangePasswordService changePasswordService) {
        this.changePasswordService = changePasswordService;
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<String>> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequest request) {
        String keycloakId = jwt.getSubject();
        String username = jwt.getClaimAsString("preferred_username");
        // The current session id (so it can be kept alive while other sessions are terminated).
        String currentSessionId = jwt.getClaimAsString("sid");
        changePasswordService.changePassword(keycloakId, username, currentSessionId, request);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully"));
    }
}
