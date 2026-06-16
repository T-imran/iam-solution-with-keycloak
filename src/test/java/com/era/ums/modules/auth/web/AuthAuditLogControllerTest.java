package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.AuthAuditLogResponse;
import com.era.ums.modules.auth.service.AuthAuditLogService;
import com.era.ums.shared.enums.AuthEventType;
import com.era.ums.shared.response.ApiResponse;
import com.era.ums.shared.response.PagedResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthAuditLogController")
class AuthAuditLogControllerTest {

    @Mock
    private AuthAuditLogService authAuditLogService;

    @InjectMocks
    private AuthAuditLogController authAuditLogController;

    private PagedResponse<AuthAuditLogResponse> pagedResponse(int count) {
        List<AuthAuditLogResponse> items = java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> AuthAuditLogResponse.builder()
                        .id(UUID.randomUUID())
                        .eventType(AuthEventType.LOGIN_SUCCESS)
                        .username("user" + i)
                        .ipAddress("10.0.0." + i)
                        .eventTime(Instant.now())
                        .build())
                .toList();

        return PagedResponse.<AuthAuditLogResponse>builder()
                .content(items)
                .page(0)
                .size(20)
                .totalElements(count)
                .totalPages(1)
                .last(true)
                .build();
    }

    // ---------------------------------------------------------------
    // GET /api/v1/audit/auth
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("GET /auth")
    class GetAuthAuditLogs {

        @Test
        @DisplayName("should return 200 with paged results when no filters provided")
        void shouldReturn200WithNoFilters() {
            when(authAuditLogService.getAuditLogs(null, null, null, null, 0, 20))
                    .thenReturn(pagedResponse(3));

            ResponseEntity<ApiResponse<PagedResponse<AuthAuditLogResponse>>> response =
                    authAuditLogController.getAuthAuditLogs(null, null, null, null, 0, 20);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().isSuccess()).isTrue();
            assertThat(response.getBody().getData().getContent()).hasSize(3);
            assertThat(response.getBody().getData().getTotalElements()).isEqualTo(3);
        }

        @Test
        @DisplayName("should return 200 with empty content when no logs exist")
        void shouldReturn200WhenEmpty() {
            when(authAuditLogService.getAuditLogs(null, null, null, null, 0, 20))
                    .thenReturn(pagedResponse(0));

            ResponseEntity<ApiResponse<PagedResponse<AuthAuditLogResponse>>> response =
                    authAuditLogController.getAuthAuditLogs(null, null, null, null, 0, 20);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().getData().getContent()).isEmpty();
        }

        @Test
        @DisplayName("should pass all filter params to service")
        void shouldPassAllFiltersToService() {
            LocalDate fromDate = LocalDate.of(2026, 6, 1);
            LocalDate toDate   = LocalDate.of(2026, 6, 15);

            when(authAuditLogService.getAuditLogs(
                    AuthEventType.LOGIN_FAILED, "ahmed", fromDate, toDate, 1, 10))
                    .thenReturn(pagedResponse(0));

            authAuditLogController.getAuthAuditLogs(
                    AuthEventType.LOGIN_FAILED, "ahmed", fromDate, toDate, 1, 10);

            verify(authAuditLogService).getAuditLogs(
                    AuthEventType.LOGIN_FAILED, "ahmed", fromDate, toDate, 1, 10);
        }

        @Test
        @DisplayName("should return correct pagination metadata from service response")
        void shouldReturnPaginationMetadata() {
            PagedResponse<AuthAuditLogResponse> serviceResponse = PagedResponse.<AuthAuditLogResponse>builder()
                    .content(List.of())
                    .page(2)
                    .size(10)
                    .totalElements(25)
                    .totalPages(3)
                    .last(false)
                    .build();
            when(authAuditLogService.getAuditLogs(null, null, null, null, 2, 10))
                    .thenReturn(serviceResponse);

            ResponseEntity<ApiResponse<PagedResponse<AuthAuditLogResponse>>> response =
                    authAuditLogController.getAuthAuditLogs(null, null, null, null, 2, 10);

            PagedResponse<AuthAuditLogResponse> data = response.getBody().getData();
            assertThat(data.getPage()).isEqualTo(2);
            assertThat(data.getSize()).isEqualTo(10);
            assertThat(data.getTotalElements()).isEqualTo(25);
            assertThat(data.getTotalPages()).isEqualTo(3);
            assertThat(data.isLast()).isFalse();
        }
    }
}
