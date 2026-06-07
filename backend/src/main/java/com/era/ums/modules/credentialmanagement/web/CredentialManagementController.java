package com.era.ums.modules.credentialmanagement.web;

import com.era.ums.modules.credentialmanagement.dto.ResetPasswordRequest;
import com.era.ums.modules.credentialmanagement.dto.ResetPasswordResponse;
import com.era.ums.modules.credentialmanagement.service.CredentialManagementService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/credentials")
public class CredentialManagementController {

    private final CredentialManagementService credentialManagementService;

    public CredentialManagementController(CredentialManagementService credentialManagementService) {
        this.credentialManagementService = credentialManagementService;
    }

    /**
     * PUT /api/v1/credentials/users/{keycloakId}/reset-password
     * SUPER_ADMIN only — resets any user's password, optionally temporary.
     */
    @PutMapping("/users/{keycloakId}/reset-password")
    public ResponseEntity<ResetPasswordResponse> resetPassword(
            @PathVariable String keycloakId,
            @Valid @RequestBody ResetPasswordRequest request) {

        ResetPasswordResponse response = credentialManagementService.resetUserPassword(keycloakId, request);
        return ResponseEntity.ok(response);
    }
}