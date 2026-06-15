package com.era.ums.modules.credential.web;

import com.era.ums.modules.credential.dto.CredentialItemResponse;
import com.era.ums.modules.credential.dto.ResetPasswordRequest;
import com.era.ums.modules.credential.dto.ResetPasswordResponse;
import com.era.ums.modules.credential.service.CredentialService;
import com.era.ums.modules.credential.swagger.CredentialControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/credentials")
public class CredentialController implements CredentialControllerDocs {

    private final CredentialService credentialService;

    public CredentialController(CredentialService credentialService) {
        this.credentialService = credentialService;
    }

    @PutMapping("/users/{userId}/reset-password")
    public ResponseEntity<ApiResponse<ResetPasswordResponse>> resetPassword(
            @PathVariable("userId") String keycloakId,
            @Valid @RequestBody ResetPasswordRequest request) {

        ResetPasswordResponse response = credentialService.resetUserPassword(keycloakId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/users/{userId}/credentials")
    public ResponseEntity<ApiResponse<List<CredentialItemResponse>>> listCredentials(
            @PathVariable("userId") String keycloakId) {

        List<CredentialItemResponse> credentials = credentialService.listUserCredentials(keycloakId);
        return ResponseEntity.ok(ApiResponse.success(credentials));
    }
}
