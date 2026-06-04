package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.CurrentUserResponse;
import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.RefreshRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.modules.auth.service.AuthService;
import com.era.ums.modules.auth.service.CurrentUserResolver;
import com.era.ums.shared.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final CurrentUserResolver currentUserResolver;
    private final AuthService authService;

    public AuthController(CurrentUserResolver currentUserResolver, AuthService authService) {
        this.currentUserResolver = currentUserResolver;
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<TokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        TokenResponse tokenResponse = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(tokenResponse));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>> refresh(@Valid @RequestBody RefreshRequest request) {
        TokenResponse tokenResponse = authService.refresh(request);
        return ResponseEntity.ok(ApiResponse.success(tokenResponse));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<String>> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(ApiResponse.success("Logged out successfully"));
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
                .isActive(currentUser.getIsActive())
                .createdAt(currentUser.getCreatedAt())
                .build();

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
