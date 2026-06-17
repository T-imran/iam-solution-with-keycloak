package com.era.ums.modules.auth.service;

import com.era.ums.modules.auth.repository.AuthAuditLogRepository;
import com.era.ums.shared.enums.AuthEventType;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthAuditService")
class AuthAuditServiceTest {

    @Mock private AuthAuditLogWriter writer;
    @Mock private AuthAuditLogRepository repository;
    @Mock private HttpServletRequest request;

    @InjectMocks private AuthAuditService authAuditService;

    /** Builds a fake JWT (header.payload.sig) with one string claim in the payload. */
    private String jwt(String claim, String value) {
        String json = "{\"" + claim + "\":\"" + value + "\"}";
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return "eyJhbGciOiJSUzI1NiJ9." + encoded + ".sig";
    }

    /** Builds a fake JWT with two string claims. */
    private String jwt(String claim1, String value1, String claim2, String value2) {
        String json = "{\"" + claim1 + "\":\"" + value1 + "\",\"" + claim2 + "\":\"" + value2 + "\"}";
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return "eyJhbGciOiJSUzI1NiJ9." + encoded + ".sig";
    }

    // ---------------------------------------------------------------
    // extractClaimFromJwt
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("extractClaimFromJwt")
    class ExtractClaimFromJwt {

        @Test
        @DisplayName("should extract a string claim from a valid JWT payload")
        void shouldExtractStringClaim() {
            String token = jwt("sub", "user-uuid-abc");

            assertThat(authAuditService.extractClaimFromJwt(token, "sub")).isEqualTo("user-uuid-abc");
        }

        @Test
        @DisplayName("should extract the correct claim when multiple claims are present")
        void shouldExtractCorrectClaimFromMultipleClaims() {
            String token = jwt("sub", "user-uuid-abc", "email", "ahmed@era.com");

            assertThat(authAuditService.extractClaimFromJwt(token, "email")).isEqualTo("ahmed@era.com");
            assertThat(authAuditService.extractClaimFromJwt(token, "sub")).isEqualTo("user-uuid-abc");
        }

        @Test
        @DisplayName("should return null when the claim does not exist in the payload")
        void shouldReturnNullForAbsentClaim() {
            String token = jwt("sub", "user-uuid-abc");

            assertThat(authAuditService.extractClaimFromJwt(token, "email")).isNull();
        }

        @Test
        @DisplayName("should return null for a null token")
        void shouldReturnNullForNullToken() {
            assertThat(authAuditService.extractClaimFromJwt(null, "sub")).isNull();
        }

        @Test
        @DisplayName("should return null for a blank token")
        void shouldReturnNullForBlankToken() {
            assertThat(authAuditService.extractClaimFromJwt("   ", "sub")).isNull();
        }

        @Test
        @DisplayName("should return null when token has fewer than 2 parts")
        void shouldReturnNullForMalformedToken() {
            assertThat(authAuditService.extractClaimFromJwt("only-one-part", "sub")).isNull();
        }
    }

    // ---------------------------------------------------------------
    // extractSubFromJwt
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("extractSubFromJwt")
    class ExtractSubFromJwt {

        @Test
        @DisplayName("should extract the sub claim from a valid JWT")
        void shouldExtractSub() {
            String token = jwt("sub", "kc-uuid-999");

            assertThat(authAuditService.extractSubFromJwt(token)).isEqualTo("kc-uuid-999");
        }

        @Test
        @DisplayName("should return null when sub claim is absent")
        void shouldReturnNullWhenSubAbsent() {
            String token = jwt("email", "ahmed@era.com");

            assertThat(authAuditService.extractSubFromJwt(token)).isNull();
        }
    }

    // ---------------------------------------------------------------
    // getCurrentDeviceId
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("getCurrentDeviceId")
    class GetCurrentDeviceId {

        @Test
        @DisplayName("should return device ID from X-Device-ID header")
        void shouldReturnDeviceId() {
            when(request.getHeader("X-Device-ID")).thenReturn("device-uuid-abc");

            assertThat(authAuditService.getCurrentDeviceId()).isEqualTo("device-uuid-abc");
        }

        @Test
        @DisplayName("should return null when X-Device-ID header is absent")
        void shouldReturnNullWhenHeaderAbsent() {
            when(request.getHeader("X-Device-ID")).thenReturn(null);

            assertThat(authAuditService.getCurrentDeviceId()).isNull();
        }

        @Test
        @DisplayName("should truncate device ID to 255 characters")
        void shouldTruncateLongDeviceId() {
            String longId = "x".repeat(300);
            when(request.getHeader("X-Device-ID")).thenReturn(longId);

            assertThat(authAuditService.getCurrentDeviceId()).hasSize(255);
        }
    }

    // ---------------------------------------------------------------
    // getClientIp
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("getClientIp")
    class GetClientIp {

        @Test
        @DisplayName("should return first IP from X-Forwarded-For header")
        void shouldReturnFirstIpFromXForwardedFor() {
            when(request.getHeader("X-Forwarded-For")).thenReturn("10.0.0.1, 10.0.0.2, 10.0.0.3");

            assertThat(authAuditService.getClientIp()).isEqualTo("10.0.0.1");
        }

        @Test
        @DisplayName("should return single IP from X-Forwarded-For without proxy chain")
        void shouldReturnSingleIpFromXForwardedFor() {
            when(request.getHeader("X-Forwarded-For")).thenReturn("192.168.1.10");

            assertThat(authAuditService.getClientIp()).isEqualTo("192.168.1.10");
        }

        @Test
        @DisplayName("should fall back to remoteAddr when X-Forwarded-For is absent")
        void shouldFallBackToRemoteAddr() {
            when(request.getHeader("X-Forwarded-For")).thenReturn(null);
            when(request.getRemoteAddr()).thenReturn("127.0.0.1");

            assertThat(authAuditService.getClientIp()).isEqualTo("127.0.0.1");
        }

        @Test
        @DisplayName("should fall back to remoteAddr when X-Forwarded-For is blank")
        void shouldFallBackToRemoteAddrWhenBlank() {
            when(request.getHeader("X-Forwarded-For")).thenReturn("   ");
            when(request.getRemoteAddr()).thenReturn("127.0.0.1");

            assertThat(authAuditService.getClientIp()).isEqualTo("127.0.0.1");
        }
    }

    // ---------------------------------------------------------------
    // hasSeenDevice
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("hasSeenDevice")
    class HasSeenDevice {

        @Test
        @DisplayName("should return true when device has previously logged in successfully")
        void shouldReturnTrueForKnownDevice() {
            when(repository.existsByKeycloakUserIdAndEventTypeAndDeviceId(
                    "kc-uuid-111", AuthEventType.LOGIN_SUCCESS, "device-abc"))
                    .thenReturn(true);

            assertThat(authAuditService.hasSeenDevice("kc-uuid-111", "device-abc")).isTrue();
        }

        @Test
        @DisplayName("should return false when device has never logged in")
        void shouldReturnFalseForNewDevice() {
            when(repository.existsByKeycloakUserIdAndEventTypeAndDeviceId(
                    "kc-uuid-111", AuthEventType.LOGIN_SUCCESS, "device-new"))
                    .thenReturn(false);

            assertThat(authAuditService.hasSeenDevice("kc-uuid-111", "device-new")).isFalse();
        }
    }

    // ---------------------------------------------------------------
    // record
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("record")
    class RecordAuditEvent {

        @Test
        @DisplayName("should delegate to writer with all resolved fields")
        void shouldDelegateToWriter() {
            when(request.getHeader("X-Forwarded-For")).thenReturn(null);
            when(request.getRemoteAddr()).thenReturn("10.0.0.1");
            when(request.getHeader("User-Agent")).thenReturn("Mozilla/5.0");
            when(request.getHeader("X-Device-ID")).thenReturn("device-abc");

            authAuditService.record(AuthEventType.LOGIN_SUCCESS, "ahmed.khan", "kc-uuid-111", "ums-admin");

            verify(writer).write(
                    AuthEventType.LOGIN_SUCCESS, "ahmed.khan", "kc-uuid-111", "ums-admin",
                    "10.0.0.1", "Mozilla/5.0", null, "device-abc");
        }

        @Test
        @DisplayName("should not throw when the writer throws — audit failure must never block the caller")
        void shouldNotThrowWhenWriterFails() {
            when(request.getHeader("X-Forwarded-For")).thenReturn(null);
            when(request.getRemoteAddr()).thenReturn("10.0.0.1");
            when(request.getHeader("User-Agent")).thenReturn(null);
            when(request.getHeader("X-Device-ID")).thenReturn(null);
            doThrow(new RuntimeException("DB down"))
                    .when(writer).write(any(), any(), any(), any(), any(), any(), any(), any());

            // must not throw
            authAuditService.record(AuthEventType.LOGIN_FAILED, "ahmed.khan", null, "ums-admin");
        }
    }
}
