package com.era.ums.modules.auth.service;

import com.era.ums.shared.enums.SyncStatus;
import com.era.ums.modules.users.service.UserService;
import com.era.ums.shared.auth.CurrentUser;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserResolverTest {

    @Mock
    private UserService userService;

    @Mock
    private Jwt jwt;

    private CurrentUserResolver currentUserResolver;

    @BeforeEach
    void setUp() {
        currentUserResolver = new CurrentUserResolver(userService);
    }

    @Test
    void resolveFromJwt_shouldReturnCurrentUserWhenUserExists() {
        String keycloakId = "test-uuid-123";
        CurrentUser currentUser = CurrentUser.builder()
                .id(1L)
                .username("test.user")
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .keycloakId(keycloakId)
                .isActive(true)
                .syncStatus(SyncStatus.ACTIVE)
                .createdAt(Instant.now())
                .build();

        when(jwt.getSubject()).thenReturn(keycloakId);
        when(userService.resolveCurrentUserByKeycloakId(keycloakId)).thenReturn(currentUser);

        var result = currentUserResolver.resolveFromJwt(jwt);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getUsername()).isEqualTo("test.user");
        assertThat(result.getKeycloakId()).isEqualTo(keycloakId);
        verify(userService).resolveCurrentUserByKeycloakId(keycloakId);
    }

    @Test
    void resolveFromJwt_shouldPropagateNotFoundFromUsersService() {
        String keycloakId = "unknown-uuid";
        when(jwt.getSubject()).thenReturn(keycloakId);
        when(userService.resolveCurrentUserByKeycloakId(keycloakId))
                .thenThrow(new ResourceNotFoundException("User not found in UMS"));

        assertThatThrownBy(() -> currentUserResolver.resolveFromJwt(jwt))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found in UMS");
    }
}
