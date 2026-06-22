package com.era.ums.modules.credential.web;

import com.era.ums.modules.credential.dto.CredentialDataResponse;
import com.era.ums.modules.credential.dto.CredentialItemResponse;
import com.era.ums.modules.credential.dto.ResetPasswordRequest;
import com.era.ums.modules.credential.dto.ResetPasswordResponse;
import com.era.ums.modules.credential.service.CredentialService;
import com.era.ums.shared.exception.AccessDeniedException;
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
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CredentialController.class)
@TestPropertySource(properties = {
        "KEYCLOAK_URL=http://localhost:8180",
        "KEYCLOAK_REALM=test-realm",
        "KEYCLOAK_CLIENT_ID=test-client",
        "KEYCLOAK_CLIENT_SECRET=test-secret"
})
@DisplayName("CredentialController")
class CredentialControllerTest {

    private static final String BASE_URL = "/api/v1/credentials";
    private static final String USER_ID = "kc-user-123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CredentialService credentialService;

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

    private ResetPasswordRequest validResetRequest() {
        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setPassword("Secret123");
        request.setConfirmPassword("Secret123");
        request.setTemporary(false);
        return request;
    }

    // -----------------------------------------------------------------------
    // PUT /users/{userId}/reset-password
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("PUT /users/{userId}/reset-password")
    class ResetPassword {

        @Test
        @DisplayName("should return 200 with the reset result on a valid request")
        void shouldReturn200OnValidRequest() throws Exception {
            when(credentialService.resetUserPassword(eq(USER_ID), any()))
                    .thenReturn(new ResetPasswordResponse("Password reset successfully.", false));

            mockMvc.perform(put(BASE_URL + "/users/" + USER_ID + "/reset-password")
                            .with(jwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validResetRequest())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.message").value("Password reset successfully."))
                    .andExpect(jsonPath("$.data.temporary").value(false));

            verify(credentialService).resetUserPassword(eq(USER_ID), any());
        }

        @Test
        @DisplayName("should return 400 when password is blank")
        void shouldReturn400WhenPasswordBlank() throws Exception {
            ResetPasswordRequest request = validResetRequest();
            request.setPassword("");

            mockMvc.perform(put(BASE_URL + "/users/" + USER_ID + "/reset-password")
                            .with(jwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }

        @Test
        @DisplayName("should return 400 when password is shorter than 8 characters")
        void shouldReturn400WhenPasswordTooShort() throws Exception {
            ResetPasswordRequest request = validResetRequest();
            request.setPassword("short");
            request.setConfirmPassword("short");

            mockMvc.perform(put(BASE_URL + "/users/" + USER_ID + "/reset-password")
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
                    .when(credentialService).resetUserPassword(eq(USER_ID), any());

            mockMvc.perform(put(BASE_URL + "/users/" + USER_ID + "/reset-password")
                            .with(jwt())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(validResetRequest())))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("Access denied: SUPER_ADMIN role required"));
        }
    }

    // -----------------------------------------------------------------------
    // GET /users/{userId}/credentials
    // -----------------------------------------------------------------------

    @Nested
    @DisplayName("GET /users/{userId}/credentials")
    class ListCredentials {

        @Test
        @DisplayName("should return 200 with the user's credential list")
        void shouldReturn200WithCredentials() throws Exception {
            CredentialItemResponse item = CredentialItemResponse.builder()
                    .id("cred-1")
                    .type("password")
                    .userLabel("My password")
                    .createdAt("2026-06-09T10:00:00Z")
                    .data(CredentialDataResponse.builder()
                            .algorithm("pbkdf2-sha256")
                            .hashIterations(27500)
                            .additionalParameters(Map.of())
                            .build())
                    .build();

            doReturn(List.of(item)).when(credentialService).listUserCredentials(eq(USER_ID));

            mockMvc.perform(get(BASE_URL + "/users/" + USER_ID + "/credentials").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data[0].id").value("cred-1"))
                    .andExpect(jsonPath("$.data[0].type").value("password"))
                    .andExpect(jsonPath("$.data[0].userLabel").value("My password"))
                    .andExpect(jsonPath("$.data[0].data.algorithm").value("pbkdf2-sha256"))
                    .andExpect(jsonPath("$.data[0].data.hashIterations").value(27500));
        }

        @Test
        @DisplayName("should return 200 with an empty list when the user has no credentials")
        void shouldReturn200WithEmptyList() throws Exception {
            doReturn(List.of()).when(credentialService).listUserCredentials(eq(USER_ID));

            mockMvc.perform(get(BASE_URL + "/users/" + USER_ID + "/credentials").with(jwt()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data").isEmpty());
        }

        @Test
        @DisplayName("should return 403 when service throws AccessDeniedException")
        void shouldReturn403WhenAccessDenied() throws Exception {
            doThrow(new AccessDeniedException("Access denied"))
                    .when(credentialService).listUserCredentials(any());

            mockMvc.perform(get(BASE_URL + "/users/" + USER_ID + "/credentials").with(jwt()))
                    .andExpect(status().isForbidden());
        }
    }
}
