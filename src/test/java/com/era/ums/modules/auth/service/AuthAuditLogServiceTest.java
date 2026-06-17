package com.era.ums.modules.auth.service;

import com.era.ums.modules.auth.domain.AuthAuditLog;
import com.era.ums.modules.auth.dto.AuthAuditLogResponse;
import com.era.ums.modules.auth.repository.AuthAuditLogRepository;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.response.PagedResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthAuditLogService")
class AuthAuditLogServiceTest {

    @Mock
    private AuthAuditLogRepository authAuditLogRepository;

    @InjectMocks
    private AuthAuditLogService authAuditLogService;

    private AuthAuditLog log(String username, AuthEventType eventType) {
        return AuthAuditLog.builder()
                .id(UUID.randomUUID())
                .eventType(eventType)
                .username(username)
                .keycloakUserId("kc-uuid-" + username)
                .clientId("ums-admin")
                .ipAddress("10.0.0.1")
                .userAgent("Mozilla/5.0")
                .failureReason(null)
                .deviceId("device-abc")
                .build();
    }

    // ---------------------------------------------------------------
    // getAuditLogs
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("getAuditLogs")
    class GetAuditLogs {

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("should return paged results with correct metadata")
        void shouldReturnPagedResultsWithMetadata() {
            List<AuthAuditLog> logs = List.of(
                    log("ahmed", AuthEventType.LOGIN_SUCCESS),
                    log("karim", AuthEventType.LOGOUT)
            );
            Page<AuthAuditLog> page = new PageImpl<>(logs);
            when(authAuditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(page);

            PagedResponse<AuthAuditLogResponse> result =
                    authAuditLogService.getAuditLogs(null, null, null, null, 0, 20);

            assertThat(result.getContent()).hasSize(2);
            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getTotalPages()).isEqualTo(1);
            assertThat(result.isLast()).isTrue();
            assertThat(result.getPage()).isEqualTo(0);
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("should return empty paged response when no results")
        void shouldReturnEmptyWhenNoResults() {
            when(authAuditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

            PagedResponse<AuthAuditLogResponse> result =
                    authAuditLogService.getAuditLogs(null, null, null, null, 0, 20);

            assertThat(result.getContent()).isEmpty();
            assertThat(result.getTotalElements()).isZero();
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("should pass correct page and size to repository")
        void shouldPassPageAndSizeToRepository() {
            when(authAuditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

            authAuditLogService.getAuditLogs(null, null, null, null, 2, 10);

            ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(authAuditLogRepository).findAll(any(Specification.class), pageableCaptor.capture());

            Pageable captured = pageableCaptor.getValue();
            assertThat(captured.getPageNumber()).isEqualTo(2);
            assertThat(captured.getPageSize()).isEqualTo(10);
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("should sort by eventTime DESC")
        void shouldSortByEventTimeDesc() {
            when(authAuditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

            authAuditLogService.getAuditLogs(null, null, null, null, 0, 20);

            ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
            verify(authAuditLogRepository).findAll(any(Specification.class), pageableCaptor.capture());

            var order = pageableCaptor.getValue().getSort().getOrderFor("eventTime");
            assertThat(order).isNotNull();
            assertThat(order.isDescending()).isTrue();
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("should correctly map all entity fields to response DTO")
        void shouldMapAllFieldsCorrectly() {
            UUID id = UUID.randomUUID();

            AuthAuditLog entity = AuthAuditLog.builder()
                    .id(id)
                    .eventType(AuthEventType.LOGIN_FAILED)
                    .username("ahmed.khan")
                    .keycloakUserId("kc-uuid-123")
                    .clientId("ums-admin")
                    .ipAddress("192.168.1.10")
                    .userAgent("Chrome/125")
                    .failureReason("WRONG_PASSWORD")
                    .deviceId("device-xyz")
                    .build();

            when(authAuditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(entity)));

            PagedResponse<AuthAuditLogResponse> result =
                    authAuditLogService.getAuditLogs(null, null, null, null, 0, 20);

            AuthAuditLogResponse dto = result.getContent().getFirst();
            assertThat(dto.getId()).isEqualTo(id);
            assertThat(dto.getEventType()).isEqualTo(AuthEventType.LOGIN_FAILED);
            assertThat(dto.getUsername()).isEqualTo("ahmed.khan");
            assertThat(dto.getKeycloakUserId()).isEqualTo("kc-uuid-123");
            assertThat(dto.getClientId()).isEqualTo("ums-admin");
            assertThat(dto.getIpAddress()).isEqualTo("192.168.1.10");
            assertThat(dto.getUserAgent()).isEqualTo("Chrome/125");
            assertThat(dto.getFailureReason()).isEqualTo("WRONG_PASSWORD");
        }

        @SuppressWarnings("unchecked")
        @Test
        @DisplayName("should call repository with a Specification for any filter combination")
        void shouldCallRepositoryWithSpecificationForFilters() {
            when(authAuditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                    .thenReturn(Page.empty());

            authAuditLogService.getAuditLogs(
                    AuthEventType.LOGIN_FAILED,
                    "ahmed",
                    LocalDate.of(2026, 6, 1),
                    LocalDate.of(2026, 6, 15),
                    0, 20);

            verify(authAuditLogRepository).findAll(any(Specification.class), any(Pageable.class));
        }
    }
}
