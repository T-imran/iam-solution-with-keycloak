package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.infrastructure.keycloak.KeycloakAdminClient;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.auth.dto.ForgotPasswordRequest;
import com.era.ums.modules.auth.dto.ForgotPasswordResetRequest;
import com.era.ums.modules.auth.dto.LoginFailureReason;
import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LoginResponse;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.RefreshRequest;
import com.era.ums.modules.auth.dto.ResetPasswordRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpResponse;
import com.era.ums.modules.otp.service.OtpService;
import com.era.ums.shared.exception.AccessDeniedException;
import com.era.ums.shared.exception.AccountTemporarilyLockedException;
import com.era.ums.shared.exception.InvalidCredentialsException;
import com.era.ums.shared.exception.TemporaryPasswordRequiredException;
import com.era.ums.shared.exception.UserDisabledException;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final KeycloakAuthClient keycloakAuthClient;
    private final KeycloakAdminClient keycloakAdminClient;
    private final TokenResourceAccessService tokenResourceAccessService;
    private final UserLoginValidationService userLoginValidationService;
    private final OtpService otpService;

    public AuthService(
            KeycloakAuthClient keycloakAuthClient,
            KeycloakAdminClient keycloakAdminClient,
            TokenResourceAccessService tokenResourceAccessService,
            UserLoginValidationService userLoginValidationService,
            OtpService otpService) {
        this.keycloakAuthClient = keycloakAuthClient;
        this.keycloakAdminClient = keycloakAdminClient;
        this.tokenResourceAccessService = tokenResourceAccessService;
        this.userLoginValidationService = userLoginValidationService;
        this.otpService = otpService;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            TokenResponse tokenResponse = keycloakAuthClient.login(request.getUsername(), request.getPassword());

            if (!tokenResourceAccessService.hasClientAccess(tokenResponse.getAccessToken(), request.getClientId())) {
                throw new AccessDeniedException(
                        "User does not have access to the requested client: " + request.getClientId());
            }

            return LoginResponse.builder()
                    .requiresPasswordReset(false)
                    .token(tokenResponse)
                    .username(request.getUsername())
                    .clientId(request.getClientId())
                    .build();
        } catch (TemporaryPasswordRequiredException ex) {
            KeycloakUserRepresentation user = keycloakAdminClient.getUserByUsername(request.getUsername());
            if (!hasTemporaryPassword(user)) {
                throw ex;
            }

            return LoginResponse.builder()
                    .requiresPasswordReset(true)
                    .username(request.getUsername())
                    .clientId(request.getClientId())
                    .build();
        } catch (InvalidCredentialsException ex) {
            LoginFailureReason reason = userLoginValidationService.validateUserStatus(request.getUsername());
            throw switch (reason) {
                case USER_DISABLED -> new UserDisabledException(
                        "Your account has been disabled. Please contact the administrator.");
                case ACCOUNT_TEMPORARILY_LOCKED -> new AccountTemporarilyLockedException(
                        "Too many failed login attempts. Please try again later.");
                case INVALID_CREDENTIALS -> new InvalidCredentialsException("Invalid username or password");
            };
        }
    }

    public TokenResponse refresh(RefreshRequest request) {
        return keycloakAuthClient.refresh(request.getRefreshToken());
    }

    public void logout(LogoutRequest request) {
        keycloakAuthClient.logout(request.getRefreshToken());
    }

    public void resetPassword(ResetPasswordRequest request) {
        KeycloakUserRepresentation user = keycloakAdminClient.getUserByUsername(request.getUsername());
        if (!hasTemporaryPassword(user)) {
            throw new IllegalArgumentException("User password is not marked as temporary");
        }

        if (!keycloakAuthClient.isTemporaryPasswordChallenge(request.getUsername(), request.getTemporaryPassword())) {
            throw new IllegalArgumentException("Temporary password is invalid");
        }

        keycloakAdminClient.resetUserPassword(user.getId(), request.getNewPassword(), false);
        keycloakAdminClient.clearUpdatePasswordRequiredAction(user.getId());
    }

    public void requestForgotPasswordOtp(ForgotPasswordRequest request) {
        otpService.requestForgotPasswordOtp(request);
    }

    public VerifyForgotPasswordOtpResponse verifyForgotPasswordOtp(VerifyForgotPasswordOtpRequest request) {
        return otpService.verifyForgotPasswordOtp(request);
    }

    public void resetForgotPassword(ForgotPasswordResetRequest request) {
        otpService.resetForgotPassword(request);
    }

    private boolean hasTemporaryPassword(KeycloakUserRepresentation user) {
        return user.getRequiredActions() != null && user.getRequiredActions().contains("UPDATE_PASSWORD");
    }
}
