package com.era.ums.modules.auth.service;

import com.era.ums.modules.users.dto.BootstrapUserRequest;
import com.era.ums.modules.users.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthBootstrapServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private Jwt jwt;

    private AuthBootstrapService authBootstrapService;

    @BeforeEach
    void setUp() {
        authBootstrapService = new AuthBootstrapService(userService);
    }

    @Test
    void bootstrapCurrentUserIfMissing_shouldDelegateToUserService() {
        when(jwt.getSubject()).thenReturn("new-uuid-123");
        when(jwt.getClaimAsString("preferred_username")).thenReturn("demo.user");
        when(jwt.getClaimAsString("email")).thenReturn("demo@example.com");
        when(jwt.getClaimAsString("given_name")).thenReturn("Demo");
        when(jwt.getClaimAsString("family_name")).thenReturn("User");

        authBootstrapService.bootstrapCurrentUserIfMissing(jwt);

        ArgumentCaptor<BootstrapUserRequest> requestCaptor = ArgumentCaptor.forClass(BootstrapUserRequest.class);
        verify(userService).bootstrapUserIfMissing(requestCaptor.capture());

        BootstrapUserRequest request = requestCaptor.getValue();
        assertThat(request.getKeycloakId()).isEqualTo("new-uuid-123");
        assertThat(request.getUsername()).isEqualTo("demo.user");
        assertThat(request.getEmail()).isEqualTo("demo@example.com");
        assertThat(request.getFirstName()).isEqualTo("Demo");
        assertThat(request.getLastName()).isEqualTo("User");
    }

    @Test
    void bootstrapCurrentUserIfMissing_shouldPassNullClaimsAsIs() {
        when(jwt.getSubject()).thenReturn("fallback-uuid-123");
        when(jwt.getClaimAsString("preferred_username")).thenReturn(null);
        when(jwt.getClaimAsString("email")).thenReturn(null);
        when(jwt.getClaimAsString("given_name")).thenReturn(null);
        when(jwt.getClaimAsString("family_name")).thenReturn(null);

        authBootstrapService.bootstrapCurrentUserIfMissing(jwt);

        ArgumentCaptor<BootstrapUserRequest> requestCaptor = ArgumentCaptor.forClass(BootstrapUserRequest.class);
        verify(userService).bootstrapUserIfMissing(requestCaptor.capture());

        BootstrapUserRequest request = requestCaptor.getValue();
        assertThat(request.getKeycloakId()).isEqualTo("fallback-uuid-123");
        assertThat(request.getUsername()).isNull();
        assertThat(request.getEmail()).isNull();
        assertThat(request.getFirstName()).isNull();
        assertThat(request.getLastName()).isNull();
    }
}
