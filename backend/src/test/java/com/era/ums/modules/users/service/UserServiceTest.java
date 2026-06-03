package com.era.ums.modules.users.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.shared.enums.SyncStatus;
import com.era.ums.modules.users.domain.User;
import com.era.ums.modules.users.dto.BootstrapUserRequest;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UserResponse;
import com.era.ums.modules.users.mapper.UserMapper;
import com.era.ums.modules.users.repository.UserRepository;
import com.era.ums.shared.auth.CurrentUser;
import com.era.ums.shared.exception.KeycloakSyncException;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private KeycloakSyncService keycloakSyncService;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, new UserMapper(), keycloakSyncService);
    }

    @Test
    void createUser_shouldPersistAndSyncToKeycloak() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("demo.user");
        request.setEmail("demo@example.com");
        request.setFirstName("Demo");
        request.setLastName("User");
        request.setPassword("StrongPass123");

        User persistedPending = User.builder()
                .id(1L)
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .isActive(true)
                .syncStatus(SyncStatus.PENDING)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        User persistedActive = User.builder()
                .id(1L)
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .keycloakId("kc-123")
                .isActive(true)
                .syncStatus(SyncStatus.ACTIVE)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(userRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(persistedPending, persistedActive);
        when(keycloakSyncService.createUser(request)).thenReturn("kc-123");

        UserResponse response = userService.createUser(request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getSyncStatus()).isEqualTo(SyncStatus.ACTIVE);
        assertThat(response.getKeycloakId()).isEqualTo("kc-123");
        verify(userRepository, times(2)).save(any(User.class));
    }

    @Test
    void createUser_shouldMarkFailedWhenKeycloakSyncFails() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("demo.user");
        request.setEmail("demo@example.com");
        request.setFirstName("Demo");
        request.setLastName("User");
        request.setPassword("StrongPass123");

        User persistedPending = User.builder()
                .id(1L)
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .isActive(true)
                .syncStatus(SyncStatus.PENDING)
                .build();

        when(userRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(persistedPending);
        when(keycloakSyncService.createUser(request)).thenThrow(new RuntimeException("Keycloak down"));

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(KeycloakSyncException.class)
                .hasMessageContaining("failed to sync");

        verify(userRepository, times(2)).save(any(User.class));
    }

    @Test
    void listUsers_shouldReturnMappedResponses() {
        User first = User.builder()
                .id(2L)
                .username("b.user")
                .email("b@example.com")
                .firstName("B")
                .lastName("User")
                .syncStatus(SyncStatus.ACTIVE)
                .isActive(true)
                .build();

        User second = User.builder()
                .id(1L)
                .username("a.user")
                .email("a@example.com")
                .firstName("A")
                .lastName("User")
                .syncStatus(SyncStatus.PENDING)
                .isActive(true)
                .build();

        when(userRepository.findAllByOrderByCreatedAtDescIdDesc()).thenReturn(List.of(first, second));

        List<UserResponse> users = userService.listUsers();

        assertThat(users).hasSize(2);
        assertThat(users.get(0).getUsername()).isEqualTo("b.user");
        assertThat(users.get(1).getUsername()).isEqualTo("a.user");
    }

    @Test
    void resolveCurrentUserByKeycloakId_shouldReturnCurrentUser() {
        User user = User.builder()
                .id(10L)
                .username("auth.user")
                .email("auth@example.com")
                .firstName("Auth")
                .lastName("User")
                .keycloakId("kc-auth-1")
                .isActive(true)
                .syncStatus(SyncStatus.ACTIVE)
                .createdAt(Instant.now())
                .build();

        when(userRepository.findByKeycloakId("kc-auth-1")).thenReturn(Optional.of(user));

        CurrentUser currentUser = userService.resolveCurrentUserByKeycloakId("kc-auth-1");

        assertThat(currentUser.getId()).isEqualTo(10L);
        assertThat(currentUser.getUsername()).isEqualTo("auth.user");
        assertThat(currentUser.getKeycloakId()).isEqualTo("kc-auth-1");
    }

    @Test
    void resolveCurrentUserByKeycloakId_shouldThrowWhenMissing() {
        when(userRepository.findByKeycloakId("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.resolveCurrentUserByKeycloakId("missing"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found in UMS");
    }

    @Test
    void bootstrapUserIfMissing_shouldCreateWhenAbsent() {
        BootstrapUserRequest request = BootstrapUserRequest.builder()
                .keycloakId("bootstrap-uuid-1234")
                .username("bootstrap.user")
                .email("bootstrap@example.com")
                .firstName("Bootstrap")
                .lastName("User")
                .build();

        when(userRepository.findByKeycloakId(request.getKeycloakId())).thenReturn(Optional.empty());

        userService.bootstrapUserIfMissing(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertThat(savedUser.getKeycloakId()).isEqualTo(request.getKeycloakId());
        assertThat(savedUser.getUsername()).isEqualTo(request.getUsername());
        assertThat(savedUser.getSyncStatus()).isEqualTo(SyncStatus.ACTIVE);
        assertThat(savedUser.getIsActive()).isTrue();
    }

    @Test
    void bootstrapUserIfMissing_shouldNotCreateWhenAlreadyPresent() {
        BootstrapUserRequest request = BootstrapUserRequest.builder()
                .keycloakId("bootstrap-uuid-1234")
                .build();

        when(userRepository.findByKeycloakId(request.getKeycloakId()))
                .thenReturn(Optional.of(User.builder().id(1L).build()));

        userService.bootstrapUserIfMissing(request);

        verify(userRepository, never()).save(any(User.class));
    }
}
