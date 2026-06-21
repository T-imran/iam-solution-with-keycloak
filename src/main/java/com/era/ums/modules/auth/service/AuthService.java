package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.infrastructure.keycloak.KeycloakAdminClient;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.auth.dto.ForgotPasswordRequest;
import com.era.ums.modules.auth.dto.ForgotPasswordResetRequest;
import com.era.ums.modules.auth.dto.ResendOtpRequest;
import com.era.ums.modules.auth.dto.LoginFailureReason;
import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LoginResponse;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.RefreshRequest;
import com.era.ums.modules.auth.dto.ResetPasswordRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpResponse;
import com.era.ums.modules.notification.service.NotificationFactory;
import com.era.ums.modules.notification.service.NotificationService;
import com.era.ums.modules.otp.service.OtpService;
import com.era.ums.shared.audit.AuditEventPublisher;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.exception.AccessDeniedException;
import com.era.ums.shared.exception.AccountTemporarilyLockedException;
import com.era.ums.shared.exception.InvalidCredentialsException;
import com.era.ums.shared.exception.TemporaryPasswordRequiredException;
import com.era.ums.shared.exception.UserDisabledException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuthService {

    private final KeycloakAuthClient keycloakAuthClient;
    private final KeycloakAdminClient keycloakAdminClient;
    private final TokenResourceAccessService tokenResourceAccessService;
    private final UserLoginValidationService userLoginValidationService;
    private final OtpService otpService;
    private final AuthAuditService authAuditService;
    private final AuditEventPublisher auditEventPublisher;
    private final NotificationService notificationService;
    private final NotificationFactory notificationFactory;

    public AuthService(
            KeycloakAuthClient keycloakAuthClient,
            KeycloakAdminClient keycloakAdminClient,
            TokenResourceAccessService tokenResourceAccessService,
            UserLoginValidationService userLoginValidationService,
            OtpService otpService,
            AuthAuditService authAuditService,
            AuditEventPublisher auditEventPublisher,
            NotificationService notificationService,
            NotificationFactory notificationFactory) {
        this.keycloakAuthClient = keycloakAuthClient;
        this.keycloakAdminClient = keycloakAdminClient;
        this.tokenResourceAccessService = tokenResourceAccessService;
        this.userLoginValidationService = userLoginValidationService;
        this.otpService = otpService;
        this.authAuditService = authAuditService;
        this.auditEventPublisher = auditEventPublisher;
        this.notificationService = notificationService;
        this.notificationFactory = notificationFactory;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            TokenResponse tokenResponse = keycloakAuthClient.login(request.getUsername(), request.getPassword());

            if (!tokenResourceAccessService.hasClientAccess(tokenResponse.getAccessToken(), request.getClientId())) {
                throw new AccessDeniedException(
                        "User does not have access to the requested client: " + request.getClientId());
            }

            String keycloakUserId = authAuditService.extractSubFromJwt(tokenResponse.getAccessToken());

            // Device check BEFORE writing the audit log so this login is not yet in history
            String deviceId = authAuditService.getCurrentDeviceId();
            boolean isNewDevice = deviceId != null && !authAuditService.hasSeenDevice(keycloakUserId, deviceId);

            auditEventPublisher.publish(AuthEventType.LOGIN_SUCCESS, request.getUsername(), keycloakUserId, request.getClientId());

            if (isNewDevice) {
                try {
                    String email = authAuditService.extractClaimFromJwt(tokenResponse.getAccessToken(), "email");
                    if (email != null) {
                        notificationService.sendEmail(
                                notificationFactory.newDeviceLogin(email, authAuditService.getClientIp(), deviceId));
                    }
                } catch (Exception ex) {
                    log.warn("New device notification failed for user {}: {}", request.getUsername(), ex.getMessage());
                }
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

            auditEventPublisher.publish(
                    AuthEventType.LOGIN_REQUIRES_PASSWORD_RESET,
                    request.getUsername(),
                    user.getId(),
                    request.getClientId());

            return LoginResponse.builder()
                    .requiresPasswordReset(true)
                    .username(request.getUsername())
                    .clientId(request.getClientId())
                    .build();
        } catch (InvalidCredentialsException ex) {
            LoginFailureReason reason = userLoginValidationService.validateUserStatus(request.getUsername());
            AuthEventType auditEvent = switch (reason) {
                case USER_DISABLED -> AuthEventType.LOGIN_BLOCKED_DISABLED;
                case ACCOUNT_TEMPORARILY_LOCKED -> AuthEventType.LOGIN_BLOCKED_LOCKED;
                case INVALID_CREDENTIALS -> AuthEventType.LOGIN_FAILED;
            };
            auditEventPublisher.publish(auditEvent, request.getUsername(), null, request.getClientId(), reason.name());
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
        TokenResponse tokenResponse = keycloakAuthClient.refresh(request.getRefreshToken());
        auditEventPublisher.publish(
                AuthEventType.TOKEN_REFRESH,
                null,
                authAuditService.extractSubFromJwt(tokenResponse.getAccessToken()),
                null);
        return tokenResponse;
    }

    public void logout(LogoutRequest request) {
        String keycloakUserId = authAuditService.extractSubFromJwt(request.getRefreshToken());
        keycloakAuthClient.logout(request.getRefreshToken());
        auditEventPublisher.publish(AuthEventType.LOGOUT, null, keycloakUserId, null);
    }

    public void resetPassword(ResetPasswordRequest request) {
        KeycloakUserRepresentation user = keycloakAdminClient.getUserByUsername(request.getUsername());
        if (!hasTemporaryPassword(user)) {
            throw new IllegalArgumentException("User password is not marked as temporary");
        }

        if (!keycloakAuthClient.verifyTemporaryPassword(request.getUsername(), request.getTemporaryPassword())) {
            throw new IllegalArgumentException("Temporary password is invalid");
        }

        keycloakAdminClient.resetUserPassword(user.getId(), request.getNewPassword(), false);
        keycloakAdminClient.clearUpdatePasswordRequiredAction(user.getId());
        auditEventPublisher.publish(AuthEventType.PASSWORD_RESET, request.getUsername(), user.getId(), null);
    }

    public void requestForgotPasswordOtp(ForgotPasswordRequest request) {
        otpService.requestForgotPasswordOtp(request);
    }

    public void resendForgotPasswordOtp(ResendOtpRequest request) {
        otpService.resendForgotPasswordOtp(request);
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
