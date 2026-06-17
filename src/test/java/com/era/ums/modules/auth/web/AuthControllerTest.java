package com.era.ums.modules.auth.web;

import com.era.ums.modules.auth.dto.LoginRequest;
import com.era.ums.modules.auth.dto.LoginResponse;
import com.era.ums.modules.auth.dto.LogoutRequest;
import com.era.ums.modules.auth.dto.RefreshRequest;
import com.era.ums.modules.auth.dto.ResetPasswordRequest;
import com.era.ums.modules.auth.dto.TokenResponse;
import com.era.ums.modules.auth.service.AuthService;
import com.era.ums.modules.auth.service.CurrentUserResolver;
import com.era.ums.shared.auth.CurrentUser;
import com.era.ums.shared.response.ApiResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController")
class AuthControllerTest {

    @Mock private AuthService authService;
    @Mock private CurrentUserResolver currentUserResolver;

    @InjectMocks
    private AuthController authController;

    private static final String ACCESS_TOKEN  = "eyJ.access.token";
    private static final String REFRESH_TOKEN = "eyJ.refresh.token";

    private TokenResponse token() {
        return TokenResponse.builder()
                .accessToken(ACCESS_TOKEN)
                .refreshToken(REFRESH_TOKEN)
                .tokenType("Bearer")
                .expiresIn(300)
                .build();
    }

    private Jwt jwt() {
        return Jwt.withTokenValue(ACCESS_TOKEN)
                .header("alg", "RS256")
                .claim("sub", "kc-user-uuid")
                .claim("preferred_username", "ahmed.khan")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }

    // ---------------------------------------------------------------
    // login
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("POST /login")
    class LoginEndpoint {

        @Test
        @DisplayName("should return 200 with token on successful login")
        void shouldReturn200WithToken() {
            LoginRequest req = new LoginRequest();
            req.setUsername("ahmed.khan");
            req.setPassword("pass");
            req.setClientId("ums-admin");

            LoginResponse loginResponse = LoginResponse.builder()
                    .requiresPasswordReset(false)
                    .token(token())
                    .username("ahmed.khan")
                    .clientId("ums-admin")
                    .build();
            when(authService.login(req)).thenReturn(loginResponse);

            ResponseEntity<ApiResponse<LoginResponse>> response = authController.login(req);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().isSuccess()).isTrue();
            assertThat(response.getBody().getData().isRequiresPasswordReset()).isFalse();
            assertThat(response.getBody().getData().getToken().getAccessToken()).isEqualTo(ACCESS_TOKEN);
        }

        @Test
        @DisplayName("should return 200 with requiresPasswordReset=true for temp password")
        void shouldReturn200WithPasswordResetFlag() {
            LoginRequest req = new LoginRequest();
            req.setUsername("ahmed.khan");
            req.setPassword("TempPass@1");
            req.setClientId("ums-admin");

            LoginResponse loginResponse = LoginResponse.builder()
                    .requiresPasswordReset(true)
                    .username("ahmed.khan")
                    .clientId("ums-admin")
                    .build();
            when(authService.login(req)).thenReturn(loginResponse);

            ResponseEntity<ApiResponse<LoginResponse>> response = authController.login(req);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().getData().isRequiresPasswordReset()).isTrue();
            assertThat(response.getBody().getData().getToken()).isNull();
        }
    }

    // ---------------------------------------------------------------
    // resetPassword
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("POST /reset-password")
    class ResetPasswordEndpoint {

        @Test
        @DisplayName("should return 200 on successful password reset")
        void shouldReturn200OnSuccess() {
            ResetPasswordRequest req = new ResetPasswordRequest();
            req.setUsername("ahmed.khan");
            req.setTemporaryPassword("TempPass@1");
            req.setNewPassword("NewPass@9");

            ResponseEntity<ApiResponse<String>> response = authController.resetPassword(req);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().isSuccess()).isTrue();
            verify(authService).resetPassword(req);
        }
    }

    // ---------------------------------------------------------------
    // refresh
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("POST /refresh")
    class RefreshEndpoint {

        @Test
        @DisplayName("should return new token on valid refresh")
        void shouldReturnNewToken() {
            RefreshRequest req = new RefreshRequest();
            req.setRefreshToken(REFRESH_TOKEN);

            when(authService.refresh(req)).thenReturn(token());

            ResponseEntity<ApiResponse<TokenResponse>> response = authController.refresh(req);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().getData().getAccessToken()).isEqualTo(ACCESS_TOKEN);
        }
    }

    // ---------------------------------------------------------------
    // logout
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("POST /logout")
    class LogoutEndpoint {

        @Test
        @DisplayName("should return 200 and delegate to service")
        void shouldReturn200AndDelegate() {
            LogoutRequest req = new LogoutRequest();
            req.setRefreshToken(REFRESH_TOKEN);

            ResponseEntity<ApiResponse<String>> response = authController.logout(req);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().getData()).isEqualTo("Logged out successfully");
            verify(authService).logout(req);
        }
    }

    // ---------------------------------------------------------------
    // getCurrentUser
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("GET /me")
    class GetCurrentUser {

        @Test
        @DisplayName("should return current user profile from JWT")
        void shouldReturnCurrentUserProfile() {
            Jwt jwt = jwt();
            CurrentUser currentUser = CurrentUser.builder()
                    .id("kc-user-uuid")
                    .username("ahmed.khan")
                    .email("ahmed@era.com")
                    .firstName("Ahmed")
                    .lastName("Khan")
                    .isActive(true)
                    .createdAt(Instant.now())
                    .build();
            when(currentUserResolver.resolveFromJwt(jwt)).thenReturn(currentUser);

            ResponseEntity<ApiResponse<com.era.ums.modules.auth.dto.CurrentUserResponse>> response =
                    authController.getCurrentUser(jwt);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().getData().getUsername()).isEqualTo("ahmed.khan");
            assertThat(response.getBody().getData().getEmail()).isEqualTo("ahmed@era.com");
        }
    }
}
