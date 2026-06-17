package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.CurrentUserResponse;
import com.era.ums.modules.auth.dto.ForgotPasswordRequest;
import com.era.ums.modules.auth.dto.ForgotPasswordResetRequest;
import com.era.ums.modules.auth.dto.ResendOtpRequest;
import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LoginResponse;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.RefreshRequest;
import com.era.ums.modules.auth.dto.ResetPasswordRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpResponse;
import com.era.ums.modules.auth.service.AuthService;
import com.era.ums.modules.auth.service.CurrentUserResolver;
import com.era.ums.modules.auth.swagger.AuthControllerDocs;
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
@RequestMapping("/api/v1/auth")
public class AuthController implements AuthControllerDocs {

    private final CurrentUserResolver currentUserResolver;
    private final AuthService authService;

    public AuthController(CurrentUserResolver currentUserResolver, AuthService authService) {
        this.currentUserResolver = currentUserResolver;
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse loginResponse = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(loginResponse));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<String>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success(
                "Password reset successfully",
                "Password reset successfully. Please login again with your new password."));
    }

    @PostMapping("/forgot-password/request-otp")
    public ResponseEntity<ApiResponse<String>> requestForgotPasswordOtp(
            @Valid @RequestBody ForgotPasswordRequest request) {
        authService.requestForgotPasswordOtp(request);
        return ResponseEntity.ok(ApiResponse.success(
                "OTP request accepted",
                "If the user exists, an OTP has been sent."));
    }

    @PostMapping("/forgot-password/resend-otp")
    public ResponseEntity<ApiResponse<String>> resendForgotPasswordOtp(
            @Valid @RequestBody ResendOtpRequest request) {
        authService.resendForgotPasswordOtp(request);
        return ResponseEntity.ok(ApiResponse.success(
                "OTP resend accepted",
                "If the user exists, a new OTP has been sent."));
    }

    @PostMapping("/forgot-password/verify-otp")
    public ResponseEntity<ApiResponse<VerifyForgotPasswordOtpResponse>> verifyForgotPasswordOtp(
            @Valid @RequestBody VerifyForgotPasswordOtpRequest request) {
        VerifyForgotPasswordOtpResponse response = authService.verifyForgotPasswordOtp(request);
        return ResponseEntity.ok(ApiResponse.success(response, "OTP verified successfully"));
    }

    @PostMapping("/forgot-password/reset-password")
    public ResponseEntity<ApiResponse<String>> resetForgotPassword(
            @Valid @RequestBody ForgotPasswordResetRequest request) {
        authService.resetForgotPassword(request);
        return ResponseEntity.ok(ApiResponse.success(
                "Password reset successfully",
                "Password reset successfully. Please login with your new password."));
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
