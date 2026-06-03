package com.era.ums.modules.users.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.shared.enums.SyncStatus;
import com.era.ums.modules.users.domain.User;
import com.era.ums.modules.users.dto.BootstrapUserRequest;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.modules.users.dto.UserResponse;
import com.era.ums.modules.users.mapper.UserMapper;
import com.era.ums.modules.users.repository.UserRepository;
import com.era.ums.shared.auth.CurrentUser;
import com.era.ums.shared.exception.DuplicateResourceException;
import com.era.ums.shared.exception.KeycloakSyncException;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final KeycloakSyncService keycloakSyncService;

    public UserService(UserRepository userRepository, UserMapper userMapper, KeycloakSyncService keycloakSyncService) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.keycloakSyncService = keycloakSyncService;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already exists: " + request.getUsername());
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists: " + request.getEmail());
        }

        User savedUser = userRepository.save(userMapper.toEntity(request));

        try {
            String keycloakId = keycloakSyncService.createUser(request);
            savedUser.setKeycloakId(keycloakId);
            savedUser.setSyncStatus(SyncStatus.ACTIVE);
            User activeUser = userRepository.save(savedUser);
            return userMapper.toResponse(activeUser);
        } catch (RuntimeException ex) {
            savedUser.setSyncStatus(SyncStatus.FAILED);
            userRepository.save(savedUser);
            throw new KeycloakSyncException("User created in UMS but failed to sync with Keycloak", ex);
        }
    }

    public List<UserResponse> listUsers() {
        return userRepository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    public UserResponse getSingleUser(String keycloakId) {
        User user = findByKeycloakIdOrThrow(keycloakId);
        return userMapper.toResponse(user);
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    @Transactional
    public UserResponse patchUser(String keycloakId, UpdateUserRequest request) {
        User user = findByKeycloakIdOrThrow(keycloakId);

        if (!hasAnyPatchField(request)) {
            throw new IllegalArgumentException("At least one field must be provided for patch update");
        }

        if (request.getUsername() != null && !request.getUsername().equals(user.getUsername())) {
            if (userRepository.existsByUsernameAndIdNot(request.getUsername(), user.getId())) {
                throw new DuplicateResourceException("Username already exists: " + request.getUsername());
            }
            user.setUsername(request.getUsername());
        }

        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmailAndIdNot(request.getEmail(), user.getId())) {
                throw new DuplicateResourceException("Email already exists: " + request.getEmail());
            }
            user.setEmail(request.getEmail());
        }

        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }

        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }

        if (request.getIsActive() != null) {
            user.setIsActive(request.getIsActive());
        }

        if (user.getKeycloakId() != null) {
            keycloakSyncService.updateUser(user.getKeycloakId(), request);
        }

        User updated = userRepository.save(user);
        return userMapper.toResponse(updated);
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    // Option B: soft delete locally + disable in Keycloak.
    @Transactional
    public void disableUser(String keycloakId) {
        User user = findByKeycloakIdOrThrow(keycloakId);

        if (Boolean.FALSE.equals(user.getIsActive())) {
           throw new IllegalStateException("User is already inactive: " + user.getUsername());
        }

        if (user.getKeycloakId() != null) {
            keycloakSyncService.disableUser(user.getKeycloakId());
        }

        user.setIsActive(false);
        userRepository.save(user);
    }

    public CurrentUser resolveCurrentUserByKeycloakId(String keycloakId) {
        User user = findByKeycloakIdOrThrow(keycloakId);

        if (!user.getIsActive()) {
            throw new ResourceNotFoundException("User is inactive: " + user.getUsername());
        }

        return CurrentUser.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .keycloakId(user.getKeycloakId())
                .isActive(user.getIsActive())
                .syncStatus(user.getSyncStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Transactional
    public void bootstrapUserIfMissing(BootstrapUserRequest request) {
        if (userRepository.findByKeycloakId(request.getKeycloakId()).isPresent()) {
            return;
        }

        String idPrefix = request.getKeycloakId().length() >= 8
                ? request.getKeycloakId().substring(0, 8)
                : request.getKeycloakId();

        User newUser = User.builder()
                .username(request.getUsername() != null ? request.getUsername() : "user-" + idPrefix)
                .email(request.getEmail() != null ? request.getEmail() : "user-" + idPrefix + "@bootstrap")
                .firstName(request.getFirstName() != null ? request.getFirstName() : "Bootstrap")
                .lastName(request.getLastName() != null ? request.getLastName() : "User")
                .keycloakId(request.getKeycloakId())
                .isActive(true)
                .syncStatus(SyncStatus.ACTIVE)
                .build();

        userRepository.save(newUser);
    }

    private User findByKeycloakIdOrThrow(String keycloakId) {
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with keycloakId: " + keycloakId
                ));
    }

    private boolean hasAnyPatchField(UpdateUserRequest request) {
        return request.getUsername() != null
                || request.getEmail() != null
                || request.getFirstName() != null
                || request.getLastName() != null
                || request.getIsActive() != null;
    }
}
