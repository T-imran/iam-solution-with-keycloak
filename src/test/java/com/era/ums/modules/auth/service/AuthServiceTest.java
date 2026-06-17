package com.era.ums.modules.auth.service;

import com.era.ums.infrastructure.keycloak.KeycloakAdminClient;
import com.era.ums.infrastructure.keycloak.KeycloakAuthClient;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.auth.dto.LoginFailureReason;
import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LoginResponse;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.ResetPasswordRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.modules.notification.dto.NotificationMessage;
import com.era.ums.modules.notification.dto.NotificationType;
import com.era.ums.modules.notification.service.NotificationFactory;
import com.era.ums.modules.notification.service.NotificationService;
import com.era.ums.modules.otp.service.OtpService;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.exception.AccessDeniedException;
import com.era.ums.shared.exception.AccountTemporarilyLockedException;
import com.era.ums.shared.exception.InvalidCredentialsException;
import com.era.ums.shared.exception.TemporaryPasswordRequiredException;
import com.era.ums.shared.exception.UserDisabledException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.lenient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock private KeycloakAuthClient keycloakAuthClient;
    @Mock private KeycloakAdminClient keycloakAdminClient;
    @Mock private TokenResourceAccessService tokenResourceAccessService;
    @Mock private UserLoginValidationService userLoginValidationService;
    @Mock private OtpService otpService;
    @Mock private AuthAuditService authAuditService;
    @Mock private NotificationService notificationService;
    @Mock private NotificationFactory notificationFactory;

    @InjectMocks
    private AuthService authService;

    private static final String USERNAME   = "ahmed.khan";
    private static final String PASSWORD   = "Secret@123";
    private static final String CLIENT_ID  = "ums-admin";
    private static final String ACCESS_TOKEN  = "eyJ.access.token";
    private static final String REFRESH_TOKEN = "eyJ.refresh.token";
    private static final String KC_USER_ID    = "kc-user-uuid-111";

    private LoginRequest loginRequest() {
        LoginRequest req = new LoginRequest();
        req.setUsername(USERNAME);
        req.setPassword(PASSWORD);
        req.setClientId(CLIENT_ID);
        return req;
    }

    private TokenResponse tokenResponse() {
        return TokenResponse.builder()
                .accessToken(ACCESS_TOKEN)
                .refreshToken(REFRESH_TOKEN)
                .tokenType("Bearer")
                .expiresIn(300)
                .build();
    }

    private KeycloakUserRepresentation kcUser(boolean tempPassword) {
        KeycloakUserRepresentation user = new KeycloakUserRepresentation();
        user.setId(KC_USER_ID);
        user.setUsername(USERNAME);
        user.setEmail("ahmed@era.com");
        user.setEnabled(true);
        if (tempPassword) {
            user.setRequiredActions(List.of("UPDATE_PASSWORD"));
        }
        return user;
    }

    // ---------------------------------------------------------------
    // login — success paths
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("login")
    class Login {

        @BeforeEach
        void commonStubs() {
            lenient().when(keycloakAuthClient.login(USERNAME, PASSWORD)).thenReturn(tokenResponse());
            lenient().when(tokenResourceAccessService.hasClientAccess(ACCESS_TOKEN, CLIENT_ID)).thenReturn(true);
            lenient().when(authAuditService.extractSubFromJwt(ACCESS_TOKEN)).thenReturn(KC_USER_ID);
        }

        @Test
        @DisplayName("should return token on successful login")
        void shouldReturnTokenOnSuccess() {
            when(authAuditService.getCurrentDeviceId()).thenReturn(null);

            LoginResponse response = authService.login(loginRequest());

            assertThat(response.isRequiresPasswordReset()).isFalse();
            assertThat(response.getToken()).isNotNull();
            assertThat(response.getToken().getAccessToken()).isEqualTo(ACCESS_TOKEN);
            assertThat(response.getUsername()).isEqualTo(USERNAME);
            assertThat(response.getClientId()).isEqualTo(CLIENT_ID);
        }

        @Test
        @DisplayName("should record LOGIN_SUCCESS audit event")
        void shouldRecordLoginSuccessAudit() {
            when(authAuditService.getCurrentDeviceId()).thenReturn(null);

            authService.login(loginRequest());

            verify(authAuditService).record(
                    eq(AuthEventType.LOGIN_SUCCESS), eq(USERNAME), eq(KC_USER_ID), eq(CLIENT_ID));
        }

        @Test
        @DisplayName("should send notification when X-Device-ID is new")
        void shouldSendNotificationForNewDevice() {
            String deviceId = "device-uuid-abc";
            NotificationMessage msg = NotificationMessage.builder()
                    .type(NotificationType.NEW_DEVICE_LOGIN)
                    .destination("ahmed@era.com")
                    .subject("New device login detected")
                    .body("body")
                    .build();

            when(authAuditService.getCurrentDeviceId()).thenReturn(deviceId);
            when(authAuditService.hasSeenDevice(KC_USER_ID, deviceId)).thenReturn(false);
            when(authAuditService.extractClaimFromJwt(ACCESS_TOKEN, "email")).thenReturn("ahmed@era.com");
            when(authAuditService.getClientIp()).thenReturn("10.0.0.1");
            when(notificationFactory.newDeviceLogin("ahmed@era.com", "10.0.0.1", deviceId)).thenReturn(msg);

            authService.login(loginRequest());

            verify(notificationService).sendEmail(msg);
        }

        @Test
        @DisplayName("should NOT send notification when X-Device-ID is absent")
        void shouldNotSendNotificationWhenNoDeviceId() {
            when(authAuditService.getCurrentDeviceId()).thenReturn(null);

            authService.login(loginRequest());

            verify(notificationService, never()).sendEmail(any());
        }

        @Test
        @DisplayName("should NOT send notification when device is already known")
        void shouldNotSendNotificationForKnownDevice() {
            String deviceId = "device-uuid-abc";
            when(authAuditService.getCurrentDeviceId()).thenReturn(deviceId);
            when(authAuditService.hasSeenDevice(KC_USER_ID, deviceId)).thenReturn(true);

            authService.login(loginRequest());

            verify(notificationService, never()).sendEmail(any());
        }

        @Test
        @DisplayName("should NOT send notification when email cannot be extracted from token")
        void shouldNotSendNotificationWhenEmailMissing() {
            String deviceId = "device-uuid-abc";
            when(authAuditService.getCurrentDeviceId()).thenReturn(deviceId);
            when(authAuditService.hasSeenDevice(KC_USER_ID, deviceId)).thenReturn(false);
            when(authAuditService.extractClaimFromJwt(ACCESS_TOKEN, "email")).thenReturn(null);

            authService.login(loginRequest());

            verify(notificationService, never()).sendEmail(any());
        }

        @Test
        @DisplayName("should throw AccessDeniedException when user lacks client access")
        void shouldThrowWhenNoClientAccess() {
            when(tokenResourceAccessService.hasClientAccess(ACCESS_TOKEN, CLIENT_ID)).thenReturn(false);

            assertThatThrownBy(() -> authService.login(loginRequest()))
                    .isInstanceOf(AccessDeniedException.class)
                    .hasMessageContaining(CLIENT_ID);
        }
    }

    // ---------------------------------------------------------------
    // login — temporary password
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("login — temporary password")
    class LoginTemporaryPassword {

        @Test
        @DisplayName("should return requiresPasswordReset when user has temporary password")
        void shouldReturnRequiresPasswordReset() {
            when(keycloakAuthClient.login(USERNAME, PASSWORD))
                    .thenThrow(new TemporaryPasswordRequiredException("Temporary password"));
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(kcUser(true));

            LoginResponse response = authService.login(loginRequest());

            assertThat(response.isRequiresPasswordReset()).isTrue();
            assertThat(response.getToken()).isNull();
            assertThat(response.getUsername()).isEqualTo(USERNAME);
        }

        @Test
        @DisplayName("should re-throw TemporaryPasswordRequiredException when user has no temp password flag")
        void shouldRethrowWhenUserHasNoTempPasswordFlag() {
            when(keycloakAuthClient.login(USERNAME, PASSWORD))
                    .thenThrow(new TemporaryPasswordRequiredException("Temporary password"));
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(kcUser(false));

            assertThatThrownBy(() -> authService.login(loginRequest()))
                    .isInstanceOf(TemporaryPasswordRequiredException.class);
        }
    }

    // ---------------------------------------------------------------
    // login — failure paths
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("login — failures")
    class LoginFailures {

        @Test
        @DisplayName("should throw InvalidCredentialsException for wrong password")
        void shouldThrowForInvalidCredentials() {
            when(keycloakAuthClient.login(USERNAME, PASSWORD))
                    .thenThrow(new InvalidCredentialsException("Bad credentials"));
            when(userLoginValidationService.validateUserStatus(USERNAME))
                    .thenReturn(LoginFailureReason.INVALID_CREDENTIALS);

            assertThatThrownBy(() -> authService.login(loginRequest()))
                    .isInstanceOf(InvalidCredentialsException.class);
        }

        @Test
        @DisplayName("should throw UserDisabledException when account is disabled")
        void shouldThrowForDisabledUser() {
            when(keycloakAuthClient.login(USERNAME, PASSWORD))
                    .thenThrow(new InvalidCredentialsException("Bad credentials"));
            when(userLoginValidationService.validateUserStatus(USERNAME))
                    .thenReturn(LoginFailureReason.USER_DISABLED);

            assertThatThrownBy(() -> authService.login(loginRequest()))
                    .isInstanceOf(UserDisabledException.class);
        }

        @Test
        @DisplayName("should throw AccountTemporarilyLockedException when brute-force limit reached")
        void shouldThrowForLockedAccount() {
            when(keycloakAuthClient.login(USERNAME, PASSWORD))
                    .thenThrow(new InvalidCredentialsException("Bad credentials"));
            when(userLoginValidationService.validateUserStatus(USERNAME))
                    .thenReturn(LoginFailureReason.ACCOUNT_TEMPORARILY_LOCKED);

            assertThatThrownBy(() -> authService.login(loginRequest()))
                    .isInstanceOf(AccountTemporarilyLockedException.class);
        }

        @Test
        @DisplayName("should record correct audit event for invalid credentials")
        void shouldRecordAuditForInvalidCredentials() {
            when(keycloakAuthClient.login(USERNAME, PASSWORD))
                    .thenThrow(new InvalidCredentialsException("Bad credentials"));
            when(userLoginValidationService.validateUserStatus(USERNAME))
                    .thenReturn(LoginFailureReason.INVALID_CREDENTIALS);

            assertThatThrownBy(() -> authService.login(loginRequest()))
                    .isInstanceOf(InvalidCredentialsException.class);

            verify(authAuditService).record(
                    eq(AuthEventType.LOGIN_FAILED), eq(USERNAME), eq(null), eq(CLIENT_ID),
                    eq(LoginFailureReason.INVALID_CREDENTIALS.name()));
        }
    }

    // ---------------------------------------------------------------
    // refresh
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("refresh")
    class Refresh {

        @Test
        @DisplayName("should return new token on valid refresh token")
        void shouldReturnNewToken() {
            TokenResponse newToken = TokenResponse.builder()
                    .accessToken("new-access-token")
                    .refreshToken("new-refresh-token")
                    .build();
            when(keycloakAuthClient.refresh(REFRESH_TOKEN)).thenReturn(newToken);
            when(authAuditService.extractSubFromJwt("new-access-token")).thenReturn(KC_USER_ID);

            var refreshRequest = new com.era.ums.modules.auth.dto.RefreshRequest();
            refreshRequest.setRefreshToken(REFRESH_TOKEN);

            var result = authService.refresh(refreshRequest);

            assertThat(result.getAccessToken()).isEqualTo("new-access-token");
            verify(authAuditService).record(
                    eq(AuthEventType.TOKEN_REFRESH), eq(null), eq(KC_USER_ID), eq(null));
        }
    }

    // ---------------------------------------------------------------
    // logout
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("logout")
    class Logout {

        @Test
        @DisplayName("should revoke refresh token and record audit event")
        void shouldRevokeTokenAndRecordAudit() {
            when(authAuditService.extractSubFromJwt(REFRESH_TOKEN)).thenReturn(KC_USER_ID);
            doNothing().when(keycloakAuthClient).logout(REFRESH_TOKEN);

            LogoutRequest req = new LogoutRequest();
            req.setRefreshToken(REFRESH_TOKEN);

            authService.logout(req);

            verify(keycloakAuthClient).logout(REFRESH_TOKEN);
            verify(authAuditService).record(
                    eq(AuthEventType.LOGOUT), eq(null), eq(KC_USER_ID), eq(null));
        }
    }

    // ---------------------------------------------------------------
    // resetPassword
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("resetPassword")
    class ResetPassword {

        @Test
        @DisplayName("should reset password successfully for user with temporary password")
        void shouldResetPasswordSuccessfully() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(kcUser(true));
            when(keycloakAuthClient.verifyTemporaryPassword(USERNAME, "TempPass@1")).thenReturn(true);

            ResetPasswordRequest req = new ResetPasswordRequest();
            req.setUsername(USERNAME);
            req.setTemporaryPassword("TempPass@1");
            req.setNewPassword("NewPass@9");

            authService.resetPassword(req);

            verify(keycloakAdminClient).resetUserPassword(KC_USER_ID, "NewPass@9", false);
            verify(keycloakAdminClient).clearUpdatePasswordRequiredAction(KC_USER_ID);
            verify(authAuditService).record(
                    eq(AuthEventType.PASSWORD_RESET), eq(USERNAME), eq(KC_USER_ID), eq(null));
        }

        @Test
        @DisplayName("should throw when user does not have a temporary password")
        void shouldThrowWhenNotTempPassword() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(kcUser(false));

            ResetPasswordRequest req = new ResetPasswordRequest();
            req.setUsername(USERNAME);
            req.setTemporaryPassword("TempPass@1");
            req.setNewPassword("NewPass@9");

            assertThatThrownBy(() -> authService.resetPassword(req))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("temporary");
        }

        @Test
        @DisplayName("should throw when temporary password is incorrect")
        void shouldThrowWhenTempPasswordWrong() {
            when(keycloakAdminClient.getUserByUsername(USERNAME)).thenReturn(kcUser(true));
            when(keycloakAuthClient.verifyTemporaryPassword(USERNAME, "WrongTemp@1")).thenReturn(false);

            ResetPasswordRequest req = new ResetPasswordRequest();
            req.setUsername(USERNAME);
            req.setTemporaryPassword("WrongTemp@1");
            req.setNewPassword("NewPass@9");

            assertThatThrownBy(() -> authService.resetPassword(req))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("invalid");
        }
    }
}
