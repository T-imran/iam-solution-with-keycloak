package com.era.ums.modules.users.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.modules.users.dto.UserResponse;
import com.era.ums.modules.users.mapper.UserMapper;
import com.era.ums.shared.auth.CurrentUser;
import com.era.ums.shared.exception.DuplicateResourceException;
import com.era.ums.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final KeycloakSyncService keycloakSyncService;
    private final UserMapper userMapper;

    public UserService(KeycloakSyncService keycloakSyncService, UserMapper userMapper) {
        this.keycloakSyncService = keycloakSyncService;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        ensureNoKeycloakDuplicate(request.getUsername(), request.getEmail(), request.getMobileNumber());
        String keycloakId = keycloakSyncService.createUser(request);
        return userMapper.toResponse(keycloakSyncService.getUser(keycloakId));
    }

    public List<UserResponse> listUsers() {
        return keycloakSyncService.listUsers().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    public UserResponse getSingleUser(String keycloakId) {
        return userMapper.toResponse(keycloakSyncService.getUser(keycloakId));
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    @Transactional
    public UserResponse patchUser(String keycloakId, UpdateUserRequest request) {
        if (!hasAnyPatchField(request)) {
            throw new IllegalArgumentException("At least one field must be provided for patch update");
        }

        KeycloakUserRepresentation before = keycloakSyncService.getUser(keycloakId);

        if (request.getUsername() != null && !request.getUsername().equals(before.getUsername())) {
            ensureNoKeycloakDuplicate(request.getUsername(), before.getEmail(), readMobileNumber(before));
        }
        if (request.getEmail() != null && !request.getEmail().equals(before.getEmail())) {
            ensureNoKeycloakDuplicate(before.getUsername(), request.getEmail(), readMobileNumber(before));
        }
        if (request.getMobileNumber() != null && !request.getMobileNumber().equals(readMobileNumber(before))) {
            ensureNoKeycloakDuplicate(before.getUsername(), before.getEmail(), request.getMobileNumber());
        }

        keycloakSyncService.updateUser(keycloakId, request);
        return userMapper.toResponse(keycloakSyncService.getUser(keycloakId));
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    // Option B in Keycloak-only mode = disable in Keycloak.
    @Transactional
    public void disableUser(String keycloakId) {
        KeycloakUserRepresentation user = keycloakSyncService.getUser(keycloakId);

        if (Boolean.FALSE.equals(user.getEnabled())) {
            throw new IllegalStateException("User is already inactive: " + user.getUsername());
        }

        keycloakSyncService.disableUser(keycloakId);
    }

    public CurrentUser resolveCurrentUserByKeycloakId(String keycloakId) {
        KeycloakUserRepresentation user = keycloakSyncService.getUser(keycloakId);

        if (Boolean.FALSE.equals(user.getEnabled())) {
            throw new ResourceNotFoundException("User is inactive: " + user.getUsername());
        }

        return CurrentUser.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .isActive(user.getEnabled())
                .createdAt(userMapper.toResponse(user).getCreatedAt())
                .build();
    }

    private void ensureNoKeycloakDuplicate(String username, String email, String mobileNumber) {
        List<KeycloakUserRepresentation> users = keycloakSyncService.listUsers();
        boolean usernameExists = users.stream().anyMatch(user -> username != null && username.equals(user.getUsername()));
        boolean emailExists = users.stream().anyMatch(user -> email != null && email.equalsIgnoreCase(user.getEmail()));
        boolean mobileExists = users.stream().anyMatch(user -> mobileNumber != null && mobileNumber.equals(readMobileNumber(user)));

        if (usernameExists) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }
        if (emailExists) {
            throw new DuplicateResourceException("Email already exists: " + email);
        }
        if (mobileExists) {
            throw new DuplicateResourceException("Mobile number already exists: " + mobileNumber);
        }
    }

    private String readMobileNumber(KeycloakUserRepresentation user) {
        if (user.getAttributes() == null || user.getAttributes().get("mobileNumber") == null) {
            return null;
        }

        Object value = user.getAttributes().get("mobileNumber");
        if (value instanceof List<?> list && !list.isEmpty()) {
            Object first = list.getFirst();
            return first == null ? null : first.toString();
        }

        return value.toString();
    }

    private boolean hasAnyPatchField(UpdateUserRequest request) {
        return request.getUsername() != null
                || request.getEmail() != null
                || request.getFirstName() != null
                || request.getLastName() != null
                || request.getIsActive() != null;
    }
}
