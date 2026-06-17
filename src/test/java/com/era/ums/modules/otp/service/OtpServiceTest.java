package com.era.ums.modules.otp.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.auth.dto.ForgotPasswordRequest;
import com.era.ums.modules.auth.dto.ForgotPasswordResetRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpResponse;
import com.era.ums.modules.auth.service.AuthAuditService;
import com.era.ums.modules.notification.service.NotificationFactory;
import com.era.ums.modules.notification.service.NotificationService;
import com.era.ums.modules.otp.config.OtpProperties;
import com.era.ums.modules.otp.domain.OtpRequest;
import com.era.ums.modules.otp.repository.OtpRequestRepository;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.enums.OtpRequestMethod;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OtpService")
class OtpServiceTest {

    @Mock private KeycloakSyncService keycloakSyncService;
    @Mock private OtpRequestRepository otpRequestRepository;
    @Mock private NotificationService notificationService;
    @Mock private NotificationFactory notificationFactory;
    @Mock private AuthAuditService authAuditService;

    @InjectMocks private OtpService otpService;

    private OtpProperties otpProperties;

    // SHA-256("123456") — pre-computed to avoid calling private hashOtp in tests
    private static final String HASH_OF_123456 = "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92";
    private static final String KC_USER_ID    = "kc-uuid-111";
    private static final String USERNAME      = "ahmed.khan";
    private static final String EMAIL         = "ahmed@era.com";
    private static final String VERIFY_TOKEN  = "verify-token-uuid";

    @BeforeEach
    void setUp() {
        otpProperties = new OtpProperties();
        // inject manually because @ConfigurationProperties is not wired by Mockito
        otpService = new OtpService(
                keycloakSyncService,
                otpRequestRepository,
                notificationService,
                notificationFactory,
                otpProperties,
                authAuditService);
    }

    private KeycloakUserRepresentation kcUser(boolean hasTempPassword) {
        KeycloakUserRepresentation user = new KeycloakUserRepresentation();
        user.setId(KC_USER_ID);
        user.setUsername(USERNAME);
        user.setEmail(EMAIL);
        user.setEnabled(true);
        if (hasTempPassword) {
            user.setRequiredActions(List.of("UPDATE_PASSWORD"));
        }
        return user;
    }

    private OtpRequest activeOtp(String otpHash) {
        return OtpRequest.builder()
                .id(1L)
                .keycloakUserId(KC_USER_ID)
                .username(USERNAME)
                .identifier(EMAIL)
                .requestMethod(OtpRequestMethod.EMAIL)
                .otpHash(otpHash)
                .expiresAt(Instant.now().plus(5, ChronoUnit.MINUTES))
                .maxAttempts(5)
                .attemptCount(0)
                .build();
    }

    // ---------------------------------------------------------------
    // requestForgotPasswordOtp
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("requestForgotPasswordOtp")
    class RequestForgotPasswordOtp {

        private ForgotPasswordRequest request() {
            ForgotPasswordRequest req = new ForgotPasswordRequest();
            req.setRequestMethod(OtpRequestMethod.EMAIL);
            req.setIdentifier(EMAIL);
            return req;
        }

        @Test
        @DisplayName("should return silently when user is not found in Keycloak")
        void shouldReturnSilentlyWhenUserNotFound() {
            when(keycloakSyncService.findUserByIdentifier(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.empty());

            otpService.requestForgotPasswordOtp(request());

            verify(otpRequestRepository, never()).save(any());
            verify(notificationService, never()).sendEmail(any());
        }

        @Test
        @DisplayName("should throw when user has a temporary password (UPDATE_PASSWORD required action)")
        void shouldThrowWhenUserHasTemporaryPassword() {
            when(keycloakSyncService.findUserByIdentifier(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(kcUser(true)));

            assertThatThrownBy(() -> otpService.requestForgotPasswordOtp(request()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("temporary password");
        }

        @Test
        @DisplayName("should record FORGOT_PASSWORD_BLOCKED audit event when user has temp password")
        void shouldRecordBlockedAuditEventForTempPassword() {
            when(keycloakSyncService.findUserByIdentifier(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(kcUser(true)));

            assertThatThrownBy(() -> otpService.requestForgotPasswordOtp(request()))
                    .isInstanceOf(IllegalArgumentException.class);

            verify(authAuditService).record(
                    eq(AuthEventType.FORGOT_PASSWORD_BLOCKED),
                    eq(USERNAME), eq(KC_USER_ID), eq(null), anyString());
        }

        @Test
        @DisplayName("should save OTP record when user is valid")
        void shouldSaveOtpForValidUser() {
            when(keycloakSyncService.findUserByIdentifier(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(kcUser(false)));
            when(otpRequestRepository.findByKeycloakUserIdAndRequestMethodAndUsedAtIsNull(KC_USER_ID, OtpRequestMethod.EMAIL))
                    .thenReturn(List.of());
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            otpService.requestForgotPasswordOtp(request());

            ArgumentCaptor<OtpRequest> captor = ArgumentCaptor.forClass(OtpRequest.class);
            verify(otpRequestRepository).save(captor.capture());
            OtpRequest saved = captor.getValue();

            assertThat(saved.getKeycloakUserId()).isEqualTo(KC_USER_ID);
            assertThat(saved.getUsername()).isEqualTo(USERNAME);
            assertThat(saved.getIdentifier()).isEqualTo(EMAIL);
            assertThat(saved.getOtpHash()).isNotBlank();
            assertThat(saved.getExpiresAt()).isAfter(Instant.now());
        }

        @Test
        @DisplayName("should invalidate existing active OTPs before creating a new one")
        void shouldInvalidateExistingOtps() {
            OtpRequest existing = activeOtp(HASH_OF_123456);
            when(keycloakSyncService.findUserByIdentifier(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(kcUser(false)));
            when(otpRequestRepository.findByKeycloakUserIdAndRequestMethodAndUsedAtIsNull(KC_USER_ID, OtpRequestMethod.EMAIL))
                    .thenReturn(List.of(existing));
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            otpService.requestForgotPasswordOtp(request());

            verify(otpRequestRepository).saveAll(any());
            assertThat(existing.getUsedAt()).isNotNull();
        }

        @Test
        @DisplayName("should send email notification for EMAIL request method")
        void shouldSendEmailNotification() {
            when(keycloakSyncService.findUserByIdentifier(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(kcUser(false)));
            when(otpRequestRepository.findByKeycloakUserIdAndRequestMethodAndUsedAtIsNull(KC_USER_ID, OtpRequestMethod.EMAIL))
                    .thenReturn(List.of());
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
            when(notificationFactory.forgotPasswordOtp(anyString(), anyString())).thenReturn(null);

            otpService.requestForgotPasswordOtp(request());

            verify(notificationService).sendEmail(any());
            verify(notificationService, never()).sendSms(any());
        }

        @Test
        @DisplayName("should normalise EMAIL identifier to lowercase before lookup")
        void shouldNormaliseEmailToLowercase() {
            ForgotPasswordRequest req = new ForgotPasswordRequest();
            req.setRequestMethod(OtpRequestMethod.EMAIL);
            req.setIdentifier("Ahmed.Khan@ERA.COM");

            when(keycloakSyncService.findUserByIdentifier("ahmed.khan@era.com", OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.empty());

            otpService.requestForgotPasswordOtp(req);

            verify(keycloakSyncService).findUserByIdentifier("ahmed.khan@era.com", OtpRequestMethod.EMAIL);
        }
    }

    // ---------------------------------------------------------------
    // verifyForgotPasswordOtp
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("verifyForgotPasswordOtp")
    class VerifyForgotPasswordOtp {

        private VerifyForgotPasswordOtpRequest request(String otp) {
            VerifyForgotPasswordOtpRequest req = new VerifyForgotPasswordOtpRequest();
            req.setRequestMethod(OtpRequestMethod.EMAIL);
            req.setIdentifier(EMAIL);
            req.setOtp(otp);
            return req;
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when no OTP record found")
        void shouldThrowWhenOtpNotFound() {
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> otpService.verifyForgotPasswordOtp(request("123456")))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should throw when OTP has already been used")
        void shouldThrowWhenOtpAlreadyUsed() {
            OtpRequest otp = activeOtp(HASH_OF_123456);
            otp.setUsedAt(Instant.now());
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(otp));

            assertThatThrownBy(() -> otpService.verifyForgotPasswordOtp(request("123456")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("used");
        }

        @Test
        @DisplayName("should throw when OTP has expired")
        void shouldThrowWhenOtpExpired() {
            OtpRequest otp = activeOtp(HASH_OF_123456);
            otp.setExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(otp));

            assertThatThrownBy(() -> otpService.verifyForgotPasswordOtp(request("123456")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("expired");
        }

        @Test
        @DisplayName("should throw when OTP has already been verified")
        void shouldThrowWhenOtpAlreadyVerified() {
            OtpRequest otp = activeOtp(HASH_OF_123456);
            otp.setVerifiedAt(Instant.now());
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(otp));

            assertThatThrownBy(() -> otpService.verifyForgotPasswordOtp(request("123456")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("verified");
        }

        @Test
        @DisplayName("should throw and record WRONG_OTP audit event when OTP is incorrect")
        void shouldThrowAndRecordAuditOnWrongOtp() {
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(activeOtp(HASH_OF_123456)));

            assertThatThrownBy(() -> otpService.verifyForgotPasswordOtp(request("999999")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid OTP");

            verify(authAuditService).record(
                    eq(AuthEventType.FORGOT_PASSWORD_OTP_FAILED),
                    eq(USERNAME), eq(KC_USER_ID), eq(null), eq("WRONG_OTP"));
        }

        @Test
        @DisplayName("should throw when attempt limit is exceeded (6th attempt with maxAttempts=5)")
        void shouldThrowWhenAttemptLimitExceeded() {
            OtpRequest otp = activeOtp(HASH_OF_123456);
            otp.setAttemptCount(5); // next increment makes it 6, which exceeds maxAttempts=5
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(otp));

            assertThatThrownBy(() -> otpService.verifyForgotPasswordOtp(request("123456")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("limit exceeded");

            verify(authAuditService).record(
                    eq(AuthEventType.FORGOT_PASSWORD_OTP_FAILED),
                    eq(USERNAME), eq(KC_USER_ID), eq(null), eq("ATTEMPT_LIMIT_EXCEEDED"));
        }

        @Test
        @DisplayName("should succeed on the 5th attempt (maxAttempts=5, attemptCount=4)")
        void shouldSucceedOnFifthAttempt() {
            OtpRequest otp = activeOtp(HASH_OF_123456);
            otp.setAttemptCount(4); // increment to 5, which equals maxAttempts — allowed
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(otp));
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            VerifyForgotPasswordOtpResponse response = otpService.verifyForgotPasswordOtp(request("123456"));

            assertThat(response.getVerificationToken()).isNotBlank();
        }

        @Test
        @DisplayName("should return verification token on correct OTP")
        void shouldReturnVerificationTokenOnCorrectOtp() {
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(activeOtp(HASH_OF_123456)));
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            VerifyForgotPasswordOtpResponse response = otpService.verifyForgotPasswordOtp(request("123456"));

            assertThat(response.getVerificationToken()).isNotBlank();
        }

        @Test
        @DisplayName("should record OTP_VERIFIED audit event on success")
        void shouldRecordVerifiedAuditOnSuccess() {
            when(otpRequestRepository.findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(EMAIL, OtpRequestMethod.EMAIL))
                    .thenReturn(Optional.of(activeOtp(HASH_OF_123456)));
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            otpService.verifyForgotPasswordOtp(request("123456"));

            verify(authAuditService).record(
                    eq(AuthEventType.FORGOT_PASSWORD_OTP_VERIFIED),
                    eq(USERNAME), eq(KC_USER_ID), eq(null));
        }
    }

    // ---------------------------------------------------------------
    // resetForgotPassword
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("resetForgotPassword")
    class ResetForgotPassword {

        private ForgotPasswordResetRequest request() {
            ForgotPasswordResetRequest req = new ForgotPasswordResetRequest();
            req.setVerificationToken(VERIFY_TOKEN);
            req.setNewPassword("NewPass@9876");
            return req;
        }

        private OtpRequest verifiedOtp() {
            OtpRequest otp = activeOtp(HASH_OF_123456);
            otp.setVerifiedAt(Instant.now().minus(1, ChronoUnit.MINUTES));
            otp.setVerificationToken(VERIFY_TOKEN);
            return otp;
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when verification token is not found")
        void shouldThrowWhenTokenNotFound() {
            when(otpRequestRepository.findByVerificationTokenAndUsedAtIsNull(VERIFY_TOKEN))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> otpService.resetForgotPassword(request()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("should throw when OTP was never verified (verifiedAt is null)")
        void shouldThrowWhenOtpNotVerified() {
            OtpRequest otp = activeOtp(HASH_OF_123456);
            otp.setVerificationToken(VERIFY_TOKEN);
            // verifiedAt is null by default
            when(otpRequestRepository.findByVerificationTokenAndUsedAtIsNull(VERIFY_TOKEN))
                    .thenReturn(Optional.of(otp));

            assertThatThrownBy(() -> otpService.resetForgotPassword(request()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("not verified");
        }

        @Test
        @DisplayName("should throw when the 10-minute reset window has expired")
        void shouldThrowWhenResetWindowExpired() {
            OtpRequest otp = verifiedOtp();
            otp.setVerifiedAt(Instant.now().minus(11, ChronoUnit.MINUTES));
            when(otpRequestRepository.findByVerificationTokenAndUsedAtIsNull(VERIFY_TOKEN))
                    .thenReturn(Optional.of(otp));

            assertThatThrownBy(() -> otpService.resetForgotPassword(request()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("expired");
        }

        @Test
        @DisplayName("should reset password and mark OTP as used on success")
        void shouldResetPasswordAndMarkOtpUsed() {
            OtpRequest otp = verifiedOtp();
            when(otpRequestRepository.findByVerificationTokenAndUsedAtIsNull(VERIFY_TOKEN))
                    .thenReturn(Optional.of(otp));
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            otpService.resetForgotPassword(request());

            verify(keycloakSyncService).resetUserPassword(KC_USER_ID, "NewPass@9876", false);
            verify(keycloakSyncService).clearUpdatePasswordRequiredAction(KC_USER_ID);
            assertThat(otp.getUsedAt()).isNotNull();
        }

        @Test
        @DisplayName("should record FORGOT_PASSWORD_RESET audit event on success")
        void shouldRecordAuditOnSuccess() {
            OtpRequest otp = verifiedOtp();
            when(otpRequestRepository.findByVerificationTokenAndUsedAtIsNull(VERIFY_TOKEN))
                    .thenReturn(Optional.of(otp));
            when(otpRequestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            otpService.resetForgotPassword(request());

            verify(authAuditService).record(
                    eq(AuthEventType.FORGOT_PASSWORD_RESET),
                    eq(USERNAME), eq(KC_USER_ID), eq(null));
        }
    }
}
