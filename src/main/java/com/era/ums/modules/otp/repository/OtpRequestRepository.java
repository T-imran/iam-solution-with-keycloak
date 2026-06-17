package com.era.ums.modules.otp.repository;

import com.era.ums.modules.otp.domain.OtpRequest;
import com.era.ums.shared.enums.OtpRequestMethod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OtpRequestRepository extends JpaRepository<OtpRequest, Long> {

    List<OtpRequest> findByKeycloakUserIdAndRequestMethodAndUsedAtIsNull(String keycloakUserId, OtpRequestMethod requestMethod);

    Optional<OtpRequest> findTopByIdentifierAndRequestMethodOrderByCreatedAtDesc(String identifier, OtpRequestMethod requestMethod);

    Optional<OtpRequest> findByVerificationTokenAndUsedAtIsNull(String verificationToken);

    long countByIdentifierAndRequestMethodAndCreatedAtAfter(String identifier, OtpRequestMethod requestMethod, Instant since);
}
