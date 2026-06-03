package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.CurrentUserResponse;
import com.era.ums.modules.auth.service.AuthBootstrapService;
import com.era.ums.modules.auth.service.CurrentUserResolver;
import com.era.ums.shared.response.ApiResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final CurrentUserResolver currentUserResolver;
    private final AuthBootstrapService authBootstrapService;

    public AuthController(CurrentUserResolver currentUserResolver, AuthBootstrapService authBootstrapService) {
        this.currentUserResolver = currentUserResolver;
        this.authBootstrapService = authBootstrapService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<CurrentUserResponse>> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        var currentUser = currentUserResolver.resolveFromJwt(jwt);
        var response = CurrentUserResponse.builder()
                .id(currentUser.getId())
                .username(currentUser.getUsername())
                .email(currentUser.getEmail())
                .firstName(currentUser.getFirstName())
                .lastName(currentUser.getLastName())
                .keycloakId(currentUser.getKeycloakId())
                .isActive(currentUser.getIsActive())
                .syncStatus(currentUser.getSyncStatus())
                .createdAt(currentUser.getCreatedAt())
                .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Profile("local")
    @PostMapping("/bootstrap")
    public ResponseEntity<ApiResponse<String>> bootstrapCurrentUser(@AuthenticationPrincipal Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid JWT token"));
        }

        authBootstrapService.bootstrapCurrentUserIfMissing(jwt);
        return ResponseEntity.ok(ApiResponse.success(
                "User registered in UMS for Keycloak ID: " + jwt.getSubject(),
                "Bootstrap successful"
        ));
    }
}
