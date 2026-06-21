package com.era.ums.modules.otp.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.auth.dto.ForgotPasswordRequest;
import com.era.ums.modules.auth.dto.ForgotPasswordResetRequest;
import com.era.ums.modules.auth.dto.ResendOtpRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpRequest;
import com.era.ums.modules.auth.dto.VerifyForgotPasswordOtpResponse;
import com.era.ums.modules.notification.service.NotificationFactory;
import com.era.ums.modules.notification.service.NotificationService;
import com.era.ums.shared.audit.AuditEventPublisher;
import com.era.ums.modules.otp.config.OtpProperties;
import com.era.ums.modules.otp.domain.OtpRequest;
import com.era.ums.modules.otp.repository.OtpRequestRepository;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.enums.OtpRequestMethod;
import com.era.ums.shared.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class OtpService {

    private final KeycloakSyncService keycloakSyncService;
    private final OtpRequestRepository otpRequestRepository;
    private final NotificationService notificationService;
    private final NotificationFactory notificationFactory;
    private final OtpProperties otpProperties;
    private final AuditEventPublisher auditEventPublisher;

    public OtpService(
            KeycloakSyncService keycloakSyncService,
            OtpRequestRepository otpRequestRepository,
            NotificationService notificationService,
            NotificationFactory notificationFactory,
            OtpProperties otpProperties,
            AuditEventPublisher auditEventPublisher) {

        this.keycloakSyncService = keycloakSyncService;
        this.otpRequestRepository = otpRequestRepository;
        this.notificationService = notificationService;
        this.notificationFactory = notificationFactory;
        this.otpProperties = otpProperties;
        this.auditEventPublisher = auditEventPublisher;
    }

    @Transactional
    public void requestForgotPasswordOtp(ForgotPasswordRequest request) {
        String identifier = normalizeIdentifier(request.getIdentifier(), request.getRequestMethod());
        Optional<KeycloakUserRepresentation> optionalUser =
                keycloakSyncService.findUserByIdentifier(identifier, request.getRequestMethod());

        if (optionalUser.isEmpty()) {
            return;
        }

        KeycloakUserRepresentation user = optionalUser.get();

        if (user.getRequiredActions() != null && user.getRequiredActions().contains("UPDATE_PASSWORD")) {
            auditEventPublisher.publish(
                    AuthEventType.FORGOT_PASSWORD_BLOCKED,
                    user.getUsername(),
                    user.getId(),
                    null,
                    "TEMPORARY_PASSWORD_ACTIVE");
            throw new IllegalArgumentException(
                    "Your account has a temporary password. Please login with your temporary password and reset it from the login screen.");
        }

        invalidateExistingOtps(user.getId(), request.getRequestMethod());

        String otp = generateOtp();
        Instant now = Instant.now();
        OtpRequest otpRequest = OtpRequest.builder()
                .keycloakUserId(user.getId())
                .username(user.getUsername())
                .identifier(identifier)
                .requestMethod(request.getRequestMethod())
                .otpHash(hashOtp(otp))
                .expiresAt(now.plus(otpProperties.getExpiryMinutes(), ChronoUnit.MINUTES))
                .maxAttempts(otpProperties.getMaxAttempts())
                .build();

        otpRequestRepository.save(otpRequest);

        auditEventPublisher.publish(
                AuthEventType.FORGOT_PASSWORD_OTP_REQUESTED,
                user.getUsername(),
                user.getId(),
                null);

        sendOtpNotification(request.getRequestMethod(), identifier, otp);
    }

    @Transactional
    public void resendForgotPasswordOtp(ResendOtpRequest request) {
        String identifier = normalizeIdentifier(request.getIdentifier(), request.getRequestMethod());
        Optional<KeycloakUserRepresentation> optionalUser =
                keycloakSyncService.findUserByIdentifier(identifier, request.getRequestMethod());

        if (optionalUser.isEmpty()) {
            return;
        }

        KeycloakUserRepresentation user = optionalUser.get();

        if (user.getRequiredActions() != null && user.getRequiredActions().contains("UPDATE_PASSWORD")) {
            auditEventPublisher.publish(
                    AuthEventType.FORGOT_PASSWORD_BLOCKED,
                    user.getUsername(),
                    user.getId(),
                    null,
                    "TEMPORARY_PASSWORD_ACTIVE");
            throw new IllegalArgumentException(
                    "Your account has a temporary password. Please login with your temporary password and reset it from the login screen.");
        }

        // Cooldown guard — prevent resend spam
        otpRequestRepository
                .findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(identifier, request.getRequestMethod())
                .ifPresent(latest -> {
                    if (latest.getCreatedAt() != null) {
                        long secondsSinceLast = ChronoUnit.SECONDS.between(latest.getCreatedAt(), Instant.now());
                        long remaining = otpProperties.getResendCooldownSeconds() - secondsSinceLast;
                        if (remaining > 0) {
                            throw new IllegalArgumentException(
                                    "Please wait " + remaining + " second(s) before requesting a new OTP.");
                        }
                    }
                });

        // Resend threshold — cap total OTPs issued per identifier per hour
        long resendsInLastHour = otpRequestRepository.countByIdentifierAndRequestMethodAndCreatedAtAfter(
                identifier, request.getRequestMethod(), Instant.now().minus(1, ChronoUnit.HOURS));
        if (resendsInLastHour >= otpProperties.getMaxResendsPerHour()) {
            throw new IllegalArgumentException(
                    "OTP resend limit reached. Please try again after an hour.");
        }

        invalidateExistingOtps(user.getId(), request.getRequestMethod());

        String otp = generateOtp();
        Instant now = Instant.now();
        OtpRequest otpRequest = OtpRequest.builder()
                .keycloakUserId(user.getId())
                .username(user.getUsername())
                .identifier(identifier)
                .requestMethod(request.getRequestMethod())
                .otpHash(hashOtp(otp))
                .expiresAt(now.plus(otpProperties.getExpiryMinutes(), ChronoUnit.MINUTES))
                .maxAttempts(otpProperties.getMaxAttempts())
                .build();

        otpRequestRepository.save(otpRequest);

        auditEventPublisher.publish(
                AuthEventType.FORGOT_PASSWORD_OTP_RESENT,
                user.getUsername(),
                user.getId(),
                null);

        sendOtpNotification(request.getRequestMethod(), identifier, otp);
    }

    @Transactional
    public VerifyForgotPasswordOtpResponse verifyForgotPasswordOtp(VerifyForgotPasswordOtpRequest request) {
        String identifier = normalizeIdentifier(request.getIdentifier(), request.getRequestMethod());
        OtpRequest otpRequest = otpRequestRepository
                .findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(identifier, request.getRequestMethod())
                .orElseThrow(() -> new ResourceNotFoundException("OTP request not found"));

        validateOtpRequestState(otpRequest);

        otpRequest.setAttemptCount(otpRequest.getAttemptCount() + 1);
        if (otpRequest.getAttemptCount() > otpRequest.getMaxAttempts()) {
            otpRequest.setUsedAt(Instant.now());
            otpRequestRepository.save(otpRequest);
            auditEventPublisher.publish(
                    AuthEventType.FORGOT_PASSWORD_OTP_FAILED,
                    otpRequest.getUsername(),
                    otpRequest.getKeycloakUserId(),
                    null,
                    "ATTEMPT_LIMIT_EXCEEDED");
            throw new IllegalArgumentException("OTP attempt limit exceeded");
        }

        if (!otpRequest.getOtpHash().equals(hashOtp(request.getOtp()))) {
            otpRequestRepository.save(otpRequest);
            auditEventPublisher.publish(
                    AuthEventType.FORGOT_PASSWORD_OTP_FAILED,
                    otpRequest.getUsername(),
                    otpRequest.getKeycloakUserId(),
                    null,
                    "WRONG_OTP");
            throw new IllegalArgumentException("Invalid OTP");
        }

        String verificationToken = UUID.randomUUID().toString();
        otpRequest.setVerifiedAt(Instant.now());
        otpRequest.setVerificationToken(verificationToken);
        otpRequestRepository.save(otpRequest);

        auditEventPublisher.publish(
                AuthEventType.FORGOT_PASSWORD_OTP_VERIFIED,
                otpRequest.getUsername(),
                otpRequest.getKeycloakUserId(),
                null);

        return VerifyForgotPasswordOtpResponse.builder()
                .verificationToken(verificationToken)
                .build();
    }

    @Transactional
    public void resetForgotPassword(ForgotPasswordResetRequest request) {
        OtpRequest otpRequest = otpRequestRepository.findByVerificationTokenAndUsedAtIsNull(request.getVerificationToken())
                .orElseThrow(() -> new ResourceNotFoundException("Verified OTP session not found"));

        if (otpRequest.getVerifiedAt() == null) {
            throw new IllegalArgumentException("OTP is not verified");
        }
        if (otpRequest.getVerifiedAt().plus(otpProperties.getResetWindowMinutes(), ChronoUnit.MINUTES)
                .isBefore(Instant.now())) {
            throw new IllegalArgumentException("Verified OTP session has expired");
        }

        keycloakSyncService.resetUserPassword(otpRequest.getKeycloakUserId(), request.getNewPassword(), false);
        keycloakSyncService.clearUpdatePasswordRequiredAction(otpRequest.getKeycloakUserId());

        otpRequest.setUsedAt(Instant.now());
        otpRequestRepository.save(otpRequest);

        auditEventPublisher.publish(
                AuthEventType.FORGOT_PASSWORD_RESET,
                otpRequest.getUsername(),
                otpRequest.getKeycloakUserId(),
                null);
    }

    private void invalidateExistingOtps(String keycloakUserId, OtpRequestMethod requestMethod) {
        List<OtpRequest> existingOtps =
                otpRequestRepository.findByKeycloakUserIdAndRequestMethodAndUsedAtIsNull(keycloakUserId, requestMethod);
        Instant now = Instant.now();
        for (OtpRequest existingOtp : existingOtps) {
            existingOtp.setUsedAt(now);
        }
        otpRequestRepository.saveAll(existingOtps);
    }

    private void validateOtpRequestState(OtpRequest otpRequest) {
        if (otpRequest.getUsedAt() != null) {
            throw new IllegalArgumentException("OTP has already been used");
        }
        if (otpRequest.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("OTP has expired");
        }
        if (otpRequest.getVerifiedAt() != null) {
            throw new IllegalArgumentException("OTP has already been verified");
        }
    }

    private void sendOtpNotification(OtpRequestMethod requestMethod, String identifier, String otp) {
        if (requestMethod == OtpRequestMethod.EMAIL) {
            notificationService.sendEmail(notificationFactory.forgotPasswordOtp(identifier, otp));
        } else {
            notificationService.sendSms(notificationFactory.forgotPasswordOtp(identifier, otp));
        }
    }

    private String generateOtp() {
        int upperBound = (int) Math.pow(10, otpProperties.getLength());
        int lowerBound = (int) Math.pow(10, otpProperties.getLength() - 1);
        return String.valueOf(ThreadLocalRandom.current().nextInt(lowerBound, upperBound));
    }

    private String hashOtp(String otp) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(otp.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is not available", ex);
        }
    }

    private String normalizeIdentifier(String identifier, OtpRequestMethod requestMethod) {
        String trimmedIdentifier = identifier.trim();
        if (requestMethod == OtpRequestMethod.EMAIL) {
            return trimmedIdentifier.toLowerCase();
        }
        return trimmedIdentifier;
    }
}
