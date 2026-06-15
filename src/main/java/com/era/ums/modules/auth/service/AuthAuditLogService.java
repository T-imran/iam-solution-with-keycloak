package com.era.ums.modules.auth.service;

import com.era.ums.modules.auth.domain.AuthAuditLog;
import com.era.ums.modules.auth.dto.AuthAuditLogResponse;
import com.era.ums.modules.auth.repository.AuthAuditLogRepository;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.response.PagedResponse;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuthAuditLogService {

    private final AuthAuditLogRepository authAuditLogRepository;

    public AuthAuditLogService(AuthAuditLogRepository authAuditLogRepository) {
        this.authAuditLogRepository = authAuditLogRepository;
    }

    public PagedResponse<AuthAuditLogResponse> getAuditLogs(
            AuthEventType eventType,
            String username,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {

        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "eventTime"));
        Specification<AuthAuditLog> spec = buildSpec(eventType, username, fromDate, toDate);

        Page<AuthAuditLog> result = authAuditLogRepository.findAll(spec, pageRequest);

        List<AuthAuditLogResponse> content = result.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PagedResponse.<AuthAuditLogResponse>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .last(result.isLast())
                .build();
    }

    private Specification<AuthAuditLog> buildSpec(
            AuthEventType eventType,
            String username,
            LocalDate fromDate,
            LocalDate toDate) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (eventType != null) {
                predicates.add(cb.equal(root.get("eventType"), eventType));
            }
            if (username != null && !username.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("username")),
                        "%" + username.toLowerCase() + "%"));
            }
            if (fromDate != null) {
                Instant from = fromDate.atStartOfDay(ZoneOffset.UTC).toInstant();
                predicates.add(cb.greaterThanOrEqualTo(root.get("eventTime"), from));
            }
            if (toDate != null) {
                // exclusive upper bound — covers full toDate day in UTC
                Instant to = toDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
                predicates.add(cb.lessThan(root.get("eventTime"), to));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private AuthAuditLogResponse toResponse(AuthAuditLog log) {
        return AuthAuditLogResponse.builder()
                .id(log.getId())
                .eventType(log.getEventType())
                .username(log.getUsername())
                .keycloakUserId(log.getKeycloakUserId())
                .clientId(log.getClientId())
                .ipAddress(log.getIpAddress())
                .userAgent(log.getUserAgent())
                .failureReason(log.getFailureReason())
                .eventTime(log.getEventTime())
                .build();
    }
}
