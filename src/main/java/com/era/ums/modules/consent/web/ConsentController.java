package com.era.ums.modules.consent.web;

import com.era.ums.modules.consent.dto.ClientConsentResponse;
import com.era.ums.modules.consent.dto.ConsentResponse;
import com.era.ums.modules.consent.dto.RevokeAllConsentsResponse;
import com.era.ums.modules.consent.dto.UserConsentsResponse;
import com.era.ums.modules.consent.service.ConsentService;
import com.era.ums.modules.consent.swagger.ConsentControllerDocs;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ConsentController implements ConsentControllerDocs {

    private final ConsentService consentService;

    public ConsentController(ConsentService consentService) {
        this.consentService = consentService;
    }

    // API 1 — All users with their consents (paginated, optional username/clientId filter)
    @GetMapping("/consents")
    public ResponseEntity<ApiResponse<PagedResponse<UserConsentsResponse>>> getAllUserConsents(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String clientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                consentService.getAllUserConsents(username, clientId, page, size)));
    }

    // API 2 — All consents for a specific user (paginated)
    @GetMapping("/users/{userId}/consents")
    public ResponseEntity<ApiResponse<PagedResponse<ConsentResponse>>> getUserConsents(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                consentService.getUserConsents(userId, page, size)));
    }

    // API 3 — All users who consented to a specific client (paginated)
    @GetMapping("/clients/{clientId}/consents")
    public ResponseEntity<ApiResponse<PagedResponse<ClientConsentResponse>>> getClientConsents(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                consentService.getClientConsents(clientId, page, size)));
    }

    // API 4 — Revoke a specific user's consent for a specific client
    @DeleteMapping("/users/{userId}/consents/{clientId}")
    public ResponseEntity<ApiResponse<Void>> revokeUserConsent(
            @PathVariable String userId,
            @PathVariable String clientId) {
        consentService.revokeUserConsent(userId, clientId);
        return ResponseEntity.ok(ApiResponse.success(null, "Consent revoked successfully"));
    }

    // API 5 — Revoke ALL users' consents for a specific client
    @DeleteMapping("/clients/{clientId}/consents")
    public ResponseEntity<ApiResponse<RevokeAllConsentsResponse>> revokeAllConsentsForClient(
            @PathVariable String clientId) {
        int revoked = consentService.revokeAllConsentsForClient(clientId);
        return ResponseEntity.ok(ApiResponse.success(
                new RevokeAllConsentsResponse("Consents revoked for all users", revoked)));
    }
}
