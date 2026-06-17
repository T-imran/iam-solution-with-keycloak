package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.ChangePasswordRequest;
import com.era.ums.modules.auth.service.ChangePasswordService;
import com.era.ums.shared.exception.InvalidCredentialsException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChangePasswordController.class)
@TestPropertySource(properties = {
        "KEYCLOAK_URL=http://localhost:8180",
        "KEYCLOAK_REALM=test-realm",
        "KEYCLOAK_CLIENT_ID=test-client",
        "KEYCLOAK_CLIENT_SECRET=test-secret"
})
@DisplayName("ChangePasswordController")
class ChangePasswordControllerTest {

    private static final String URL = "/api/v1/auth/change-password";
    private static final String KEYCLOAK_ID = "kc-1";
    private static final String USERNAME = "alice";
    private static final String SESSION_ID = "sess-1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ChangePasswordService changePasswordService;

    @TestConfiguration
    static class TestSecurityConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return Mockito.mock(JwtDecoder.class);
        }
    }

    // The shared @WebMvcTest context reuses the same mock across methods; reset it so
    // invocation/stub state from one test never leaks into another (e.g. never-verify checks).
    @BeforeEach
    void resetMocks() {
        Mockito.reset(changePasswordService);
    }

    // -----------------------------------------------------------------------
    // Helpers
    // -----------------------------------------------------------------------

    private ChangePasswordRequest validRequest() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setCurrentPassword("OldPass123");
        request.setNewPassword("NewPass123");
        request.setConfirmPassword("NewPass123");
        return request;
    }

    /**
     * Builds a request post-processor carrying a JWT whose claims the controller reads:
     * subject (keycloakId), preferred_username, and sid (current session id).
     */
    private static org.springframework.test.web.servlet.request.RequestPostProcessor authedJwt() {
        return jwt().jwt(builder -> builder
                .subject(KEYCLOAK_ID)
                .claim("preferred_username", USERNAME)
                .claim("sid", SESSION_ID));
    }

    // -----------------------------------------------------------------------
    // POST /api/v1/auth/change-password
    // -----------------------------------------------------------------------

    @Test
    @DisplayName("should return 200 and pass JWT claims (sub, preferred_username, sid) to the service")
    void shouldReturn200AndForwardJwtClaims() throws Exception {
        mockMvc.perform(post(URL)
                        .with(authedJwt())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("Password changed successfully"));

        verify(changePasswordService).changePassword(
                eq(KEYCLOAK_ID), eq(USERNAME), eq(SESSION_ID), any(ChangePasswordRequest.class));
    }

    @Nested
    @DisplayName("request body validation")
    class Validation {

        @Test
        @DisplayName("should return 400 and skip the service when current password is blank")
        void shouldReturn400WhenCurrentPasswordBlank() throws Exception {
            ChangePasswordRequest request = validRequest();
            request.setCurrentPassword("");

            mockMvc.perform(post(URL)
                            .with(authedJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));

            verify(changePasswordService, never()).changePassword(any(), any(), any(), any());
        }

        @Test
        @DisplayName("should return 400 when new password is shorter than 8 characters")
        void shouldReturn400WhenNewPasswordTooShort() throws Exception {
            ChangePasswordRequest request = validRequest();
            request.setNewPassword("short");
            request.setConfirmPassword("short");

            mockMvc.perform(post(URL)
                            .with(authedJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));

            verify(changePasswordService, never()).changePassword(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("service-thrown errors mapped by GlobalExceptionHandler")
    class ServiceErrors {

        @Test
        @DisplayName("should return 400 when service throws IllegalArgumentException (e.g. same/ mismatched password)")
        void shouldReturn400OnIllegalArgument() throws Exception {
            doThrow(new IllegalArgumentException("New password must be different from the current password"))
                    .when(changePasswordService).changePassword(any(), any(), any(), any());

            mockMvc.perform(post(URL)
                            .with(authedJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("New password must be different from the current password"));
        }

        @Test
        @DisplayName("should return 401 when service throws InvalidCredentialsException (wrong current password)")
        void shouldReturn401OnInvalidCredentials() throws Exception {
            doThrow(new InvalidCredentialsException("Current password is incorrect"))
                    .when(changePasswordService).changePassword(any(), any(), any(), any());

            mockMvc.perform(post(URL)
                            .with(authedJwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validRequest())))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("Current password is incorrect"));
        }
    }
}
