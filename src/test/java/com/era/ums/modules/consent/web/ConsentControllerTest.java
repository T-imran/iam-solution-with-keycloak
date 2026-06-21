package com.era.ums.modules.consent.web;

import com.era.ums.modules.consent.dto.ClientConsentResponse;
import com.era.ums.modules.consent.dto.ConsentResponse;
import com.era.ums.modules.consent.dto.UserConsentsResponse;
import com.era.ums.modules.consent.service.ConsentService;
import com.era.ums.shared.exception.AccessDeniedException;
import com.era.ums.shared.response.PagedResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConsentController.class)
@TestPropertySource(properties = {
        "KEYCLOAK_URL=http://localhost:8180",
        "KEYCLOAK_REALM=test-realm",
        "KEYCLOAK_CLIENT_ID=test-client",
        "KEYCLOAK_CLIENT_SECRET=test-secret"
})
@DisplayName("ConsentController")
class ConsentControllerTest {

    private static final String BASE = "/api/v1";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConsentService consentService;

    @TestConfiguration
    static class TestSecurityConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return Mockito.mock(JwtDecoder.class);
        }
    }

    // The shared @WebMvcTest context reuses the same mock across methods; reset it so
    // invocation/stub state from one test never leaks into another.
    @BeforeEach
    void resetMocks() {
        Mockito.reset(consentService);
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private <T> PagedResponse<T> page(List<T> content) {
        return PagedResponse.<T>builder()
                .content(content)
                .page(0)
                .size(20)
                .totalElements(content.size())
                .totalPages(content.isEmpty() ? 0 : 1)
                .last(true)
                .build();
    }

    // =======================================================================
    // API 1 — GET /consents
    // =======================================================================

    @Nested
    @DisplayName("GET /consents")
    class GetAllUserConsents {

        @Test
        @DisplayName("should return 200 with paged user consents and forward the username/clientId filters")
        void shouldReturn200AndForwardFilters() throws Exception {
            UserConsentsResponse uc = UserConsentsResponse.builder()
                    .userId("u1").username("alice").email("alice@test.com")
                    .consents(List.of(ConsentResponse.builder().clientId("app1").clientName("App One").build()))
                    .build();
            when(consentService.getAllUserConsents(eq("ali"), eq("app1"), anyInt(), anyInt()))
                    .thenReturn(page(List.of(uc)));

            mockMvc.perform(get(BASE + "/consents")
                            .param("username", "ali")
                            .param("clientId", "app1")
                            .with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.content[0].userId").value("u1"))
                    .andExpect(jsonPath("$.data.content[0].consents[0].clientId").value("app1"))
                    .andExpect(jsonPath("$.data.totalElements").value(1));

            verify(consentService).getAllUserConsents(eq("ali"), eq("app1"), anyInt(), anyInt());
        }

        @Test
        @DisplayName("should default filters to null and pagination to 0/20 when no params are given")
        void shouldUseDefaultsWhenNoParams() throws Exception {
            when(consentService.getAllUserConsents(isNull(), isNull(), eq(0), eq(20)))
                    .thenReturn(page(List.of()));

            mockMvc.perform(get(BASE + "/consents").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.content").isEmpty());

            verify(consentService).getAllUserConsents(isNull(), isNull(), eq(0), eq(20));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403() throws Exception {
            doThrow(new AccessDeniedException("Access denied: SUPER_ADMIN role required"))
                    .when(consentService).getAllUserConsents(any(), any(), anyInt(), anyInt());

            mockMvc.perform(get(BASE + "/consents").with(jwt()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("Access denied: SUPER_ADMIN role required"));
        }
    }

    // =======================================================================
    // API 2 — GET /users/{userId}/consents
    // =======================================================================

    @Nested
    @DisplayName("GET /users/{userId}/consents")
    class GetUserConsents {

        @Test
        @DisplayName("should return 200 with the user's consents")
        void shouldReturn200() throws Exception {
            when(consentService.getUserConsents(eq("u1"), anyInt(), anyInt()))
                    .thenReturn(page(List.of(
                            ConsentResponse.builder().clientId("app1").clientName("App One")
                                    .grantedScopes(List.of("openid", "email")).build())));

            mockMvc.perform(get(BASE + "/users/u1/consents").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.content[0].clientId").value("app1"))
                    .andExpect(jsonPath("$.data.content[0].grantedScopes[0]").value("openid"));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(consentService).getUserConsents(any(), anyInt(), anyInt());

            mockMvc.perform(get(BASE + "/users/u1/consents").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }

    // =======================================================================
    // API 3 — GET /clients/{clientId}/consents
    // =======================================================================

    @Nested
    @DisplayName("GET /clients/{clientId}/consents")
    class GetClientConsents {

        @Test
        @DisplayName("should return 200 with the users who consented to the client")
        void shouldReturn200() throws Exception {
            when(consentService.getClientConsents(eq("app1"), anyInt(), anyInt()))
                    .thenReturn(page(List.of(
                            ClientConsentResponse.builder().userId("u1").username("alice")
                                    .email("alice@test.com").grantedScopes(List.of("openid")).build())));

            mockMvc.perform(get(BASE + "/clients/app1/consents").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.content[0].userId").value("u1"))
                    .andExpect(jsonPath("$.data.content[0].username").value("alice"));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(consentService).getClientConsents(any(), anyInt(), anyInt());

            mockMvc.perform(get(BASE + "/clients/app1/consents").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }

    // =======================================================================
    // API 4 — DELETE /users/{userId}/consents/{clientId}
    // =======================================================================

    @Nested
    @DisplayName("DELETE /users/{userId}/consents/{clientId}")
    class RevokeUserConsent {

        @Test
        @DisplayName("should revoke and return 200 with success message")
        void shouldReturn200() throws Exception {
            mockMvc.perform(delete(BASE + "/users/u1/consents/app1").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Consent revoked successfully"));

            verify(consentService).revokeUserConsent(eq("u1"), eq("app1"));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(consentService).revokeUserConsent(any(), any());

            mockMvc.perform(delete(BASE + "/users/u1/consents/app1").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }

    // =======================================================================
    // API 5 — DELETE /clients/{clientId}/consents
    // =======================================================================

    @Nested
    @DisplayName("DELETE /clients/{clientId}/consents")
    class RevokeAllConsentsForClient {

        @Test
        @DisplayName("should return 200 with the revoked count")
        void shouldReturn200WithCount() throws Exception {
            when(consentService.revokeAllConsentsForClient(eq("app1"))).thenReturn(3);

            mockMvc.perform(delete(BASE + "/clients/app1/consents").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.message").value("Consents revoked for all users"))
                    .andExpect(jsonPath("$.data.revokedCount").value(3));

            verify(consentService).revokeAllConsentsForClient(eq("app1"));
        }

        @Test
        @DisplayName("should return 200 with revokedCount 0 when no user held the consent")
        void shouldReturn200WithZeroCount() throws Exception {
            when(consentService.revokeAllConsentsForClient(eq("app1"))).thenReturn(0);

            mockMvc.perform(delete(BASE + "/clients/app1/consents").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.revokedCount").value(0));
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(consentService).revokeAllConsentsForClient(any());

            mockMvc.perform(delete(BASE + "/clients/app1/consents").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }
}
