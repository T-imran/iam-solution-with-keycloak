package com.era.ums.modules.bruteforce.web;

import com.era.ums.modules.bruteforce.dto.BruteForceConfigRequest;
import com.era.ums.modules.bruteforce.dto.BruteForceConfigResponse;
import com.era.ums.modules.bruteforce.dto.LockedUserResponse;
import com.era.ums.modules.bruteforce.dto.UserBruteForceStatusResponse;
import com.era.ums.modules.bruteforce.service.BruteForceService;
import com.era.ums.shared.exception.AccessDeniedException;
import com.era.ums.shared.response.PagedResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BruteForceController.class)
@TestPropertySource(properties = {
        "KEYCLOAK_URL=http://localhost:8180",
        "KEYCLOAK_REALM=test-realm",
        "KEYCLOAK_CLIENT_ID=test-client",
        "KEYCLOAK_CLIENT_SECRET=test-secret"
})
@DisplayName("BruteForceController")
class BruteForceControllerTest {

    private static final String BASE_URL = "/api/v1/brute-force";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private BruteForceService bruteForceService;

    @TestConfiguration
    static class TestSecurityConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return Mockito.mock(JwtDecoder.class);
        }
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private BruteForceConfigResponse mockConfigResponse() {
        return BruteForceConfigResponse.builder()
                .bruteForceProtected(true)
                .permanentLockout(false)
                .maxLoginFailures(10)
                .waitIncrementSeconds(60)
                .maxFailureWaitSeconds(900)
                .failureResetTimeSeconds(43200)
                .quickLoginCheckMilliSeconds(1000L)
                .minimumQuickLoginWaitSeconds(60)
                .bruteForceStrategy("MULTIPLE")
                .maxSecondaryAuthenticationFailures(3)
                .maxTemporaryLockouts(0)
                .build();
    }

    private BruteForceConfigRequest validConfigRequest() {
        BruteForceConfigRequest request = new BruteForceConfigRequest();
        request.setBruteForceProtected(true);
        request.setPermanentLockout(false);
        request.setMaxLoginFailures(10);
        request.setWaitIncrementSeconds(60);
        request.setMaxFailureWaitSeconds(900);
        request.setFailureResetTimeSeconds(43200);
        request.setQuickLoginCheckMilliSeconds(1000L);
        request.setMinimumQuickLoginWaitSeconds(60);
        request.setBruteForceStrategy("MULTIPLE");
        request.setMaxSecondaryAuthenticationFailures(3);
        request.setMaxTemporaryLockouts(0);
        return request;
    }

    // -----------------------------------------------------------------------
    // API 1 — GET /config
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /config")
    class GetConfig {

        @Test
        @DisplayName("should return 200 with brute force config")
        void shouldReturn200WithConfig() throws Exception {
            when(bruteForceService.getConfig()).thenReturn(mockConfigResponse());

            mockMvc.perform(get(BASE_URL + "/config").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.bruteForceProtected").value(true))
                    .andExpect(jsonPath("$.data.maxLoginFailures").value(10))
                    .andExpect(jsonPath("$.data.bruteForceStrategy").value("MULTIPLE"))
                    .andExpect(jsonPath("$.data.mode").value("LOCKOUT_TEMPORARILY"));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403WhenAccessDenied() throws Exception {
            doThrow(new AccessDeniedException("Access denied: SUPER_ADMIN role required"))
                    .when(bruteForceService).getConfig();

            mockMvc.perform(get(BASE_URL + "/config").with(jwt()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("Access denied: SUPER_ADMIN role required"));
        }
    }

    // -----------------------------------------------------------------------
    // API 2 — PUT /config
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("PUT /config")
    class UpdateConfig {

        @Test
        @DisplayName("should return 200 with updated config on valid request")
        void shouldReturn200WithUpdatedConfig() throws Exception {
            when(bruteForceService.updateConfig(any())).thenReturn(mockConfigResponse());

            mockMvc.perform(put(BASE_URL + "/config")
                            .with(jwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validConfigRequest())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.maxLoginFailures").value(10))
                    .andExpect(jsonPath("$.data.mode").value("LOCKOUT_TEMPORARILY"));
        }

        @Test
        @DisplayName("should return 400 when bruteForceStrategy is invalid")
        void shouldReturn400WhenStrategyIsInvalid() throws Exception {
            BruteForceConfigRequest request = validConfigRequest();
            request.setBruteForceStrategy("INVALID");

            mockMvc.perform(put(BASE_URL + "/config")
                            .with(jwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("should return 400 when maxLoginFailures is less than 1")
        void shouldReturn400WhenMaxLoginFailuresIsZero() throws Exception {
            BruteForceConfigRequest request = validConfigRequest();
            request.setMaxLoginFailures(0);

            mockMvc.perform(put(BASE_URL + "/config")
                            .with(jwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403WhenAccessDenied() throws Exception {
            doThrow(new AccessDeniedException("Access denied: SUPER_ADMIN role required"))
                    .when(bruteForceService).updateConfig(any());

            mockMvc.perform(put(BASE_URL + "/config")
                            .with(jwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validConfigRequest())))
                    .andExpect(status().isForbidden());
        }
    }

    // -----------------------------------------------------------------------
    // API 3 — GET /users/{userId}/status
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /users/{userId}/status")
    class GetUserStatus {

        @Test
        @DisplayName("should return 200 with user brute force status")
        void shouldReturn200WithUserStatus() throws Exception {
            String userId = "user-abc-123";
            UserBruteForceStatusResponse statusResponse = UserBruteForceStatusResponse.builder()
                    .userId(userId)
                    .locked(true)
                    .numFailures(5)
                    .lastFailure("2026-06-09T10:00:00Z")
                    .lastIPFailure("10.0.0.1")
                    .build();

            when(bruteForceService.getUserStatus(eq(userId))).thenReturn(statusResponse);

            mockMvc.perform(get(BASE_URL + "/users/" + userId + "/status").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.userId").value(userId))
                    .andExpect(jsonPath("$.data.locked").value(true))
                    .andExpect(jsonPath("$.data.numFailures").value(5))
                    .andExpect(jsonPath("$.data.lastIPFailure").value("10.0.0.1"));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403WhenAccessDenied() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(bruteForceService).getUserStatus(any());

            mockMvc.perform(get(BASE_URL + "/users/user-abc-123/status").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }

    // -----------------------------------------------------------------------
    // API 4 — DELETE /users/{userId}/unlock
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("DELETE /users/{userId}/unlock")
    class UnlockUser {

        @Test
        @DisplayName("should return 200 with success message after unlocking user")
        void shouldReturn200WithSuccessMessage() throws Exception {
            String userId = "user-abc-123";

            mockMvc.perform(delete(BASE_URL + "/users/" + userId + "/unlock").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Brute force lock cleared for user"));

            verify(bruteForceService).unlockUser(eq(userId));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403WhenAccessDenied() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(bruteForceService).unlockUser(any());

            mockMvc.perform(delete(BASE_URL + "/users/user-abc-123/unlock").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }

    // -----------------------------------------------------------------------
    // API 5 — DELETE /users/unlock
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("DELETE /users/unlock")
    class UnlockAllUsers {

        @Test
        @DisplayName("should return 200 with success message after unlocking all users")
        void shouldReturn200WithSuccessMessage() throws Exception {
            mockMvc.perform(delete(BASE_URL + "/users/unlock").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Brute force lock cleared for all users"));

            verify(bruteForceService).unlockAllUsers();
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403WhenAccessDenied() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(bruteForceService).unlockAllUsers();

            mockMvc.perform(delete(BASE_URL + "/users/unlock").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }

    // -----------------------------------------------------------------------
    // API 6 — GET /users/locked
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /users/locked")
    class GetLockedUsers {

        @Test
        @DisplayName("should return 200 with paginated list of locked users")
        void shouldReturn200WithLockedUsers() throws Exception {
            List<LockedUserResponse> lockedUsers = List.of(
                    LockedUserResponse.builder()
                            .userId("id-1")
                            .username("john")
                            .email("john@test.com")
                            .numFailures(5)
                            .lastFailure("2026-06-09T10:00:00Z")
                            .lastIPFailure("10.0.0.1")
                            .build()
            );

            PagedResponse<LockedUserResponse> pagedResponse = PagedResponse.<LockedUserResponse>builder()
                    .content(lockedUsers)
                    .page(0)
                    .size(20)
                    .totalElements(1)
                    .totalPages(1)
                    .last(true)
                    .build();

            when(bruteForceService.getLockedUsers(0, 20)).thenReturn(pagedResponse);

            mockMvc.perform(get(BASE_URL + "/users/locked").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.content[0].userId").value("id-1"))
                    .andExpect(jsonPath("$.data.content[0].username").value("john"))
                    .andExpect(jsonPath("$.data.content[0].numFailures").value(5))
                    .andExpect(jsonPath("$.data.totalElements").value(1))
                    .andExpect(jsonPath("$.data.totalPages").value(1))
                    .andExpect(jsonPath("$.data.last").value(true));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403WhenAccessDenied() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(bruteForceService).getLockedUsers(anyInt(), anyInt());

            mockMvc.perform(get(BASE_URL + "/users/locked").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }
}
