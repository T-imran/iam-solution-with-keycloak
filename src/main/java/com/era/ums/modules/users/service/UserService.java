package com.era.ums.modules.users.service;

import com.era.ums.infrastructure.keycloak.KeycloakSyncService;
import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.notification.dto.NotificationMessage;
import com.era.ums.modules.notification.service.NotificationFactory;
import com.era.ums.modules.notification.service.NotificationService;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UpdateUserRequest;
import com.era.ums.modules.users.dto.UserResponse;
import com.era.ums.modules.users.mapper.UserMapper;
import com.era.ums.shared.auth.CurrentUser;
import com.era.ums.shared.exception.DuplicateResourceException;
import com.era.ums.shared.exception.ResourceNotFoundException;
import com.era.ums.shared.response.PagedResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class UserService {

    private final KeycloakSyncService keycloakSyncService;
    private final UserMapper userMapper;
    private final NotificationService notificationService;
    private final NotificationFactory notificationFactory;

    @Value("${app.use-fixed-suggested-password:false}")
    private boolean useFixedSuggestedPassword;

    public UserService(KeycloakSyncService keycloakSyncService, UserMapper userMapper, NotificationService notificationService, NotificationFactory notificationFactory) {
        this.keycloakSyncService = keycloakSyncService;
        this.userMapper = userMapper;
        this.notificationService = notificationService;
        this.notificationFactory = notificationFactory;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        ensureNoKeycloakDuplicate(request.getUsername(), request.getEmail(), request.getMobileNumber());

//        if (umsApprovalConfig.getApproval().isUserCreationRequest()) {
//            // In a real implementation, this would create a pending approval request entity
//            // and return a response indicating the request is under review.
//            throw new UnsupportedOperationException("User creation approval flow is not implemented yet");
//        } else {

            // set the password (temporary for first login) to a generated value that meets common password policies.
            String temporaryPassword = generateSuggestedPassword();
            request.setPassword(temporaryPassword);

            String keycloakId = keycloakSyncService.createUser(request);

            // send email to the user with the temporary password and instructions to change it on first login
            NotificationMessage message =
                    notificationFactory.temporaryPassword(request.getEmail(), temporaryPassword);

            notificationService.sendEmail(message);

            return userMapper.toResponseFromRequest(request, keycloakId);
//        }


    }

    public PagedResponse<UserResponse> listUsers(String search,
                                                 String username,
                                                 String email,
                                                 int page,
                                                 int size) {

        // Run both calls — list and count use the same filters
        // so results are consistent with each other
        List<UserResponse> content = keycloakSyncService
                .listUsers(search, username, email, page, size)
                .stream()
                .map(this::withBruteForceStatus)
                .map(userMapper::toResponse)
                .toList();

        int totalElements = keycloakSyncService.getUserCount(search, username, email);

        // Derive pagination metadata from what we know
        int totalPages = size > 0
                ? (int) Math.ceil((double) totalElements / size)
                : 0;

        boolean isLast = totalPages == 0 || page >= totalPages - 1;

        return PagedResponse.<UserResponse>builder()
                .content(content)
                .page(page)
                .size(size)
                .totalElements(totalElements)
                .totalPages(totalPages)
                .last(isLast)
                .build();
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    public UserResponse getSingleUser(String keycloakId) {
        return userMapper.toResponse(withBruteForceStatus(keycloakSyncService.getUser(keycloakId)));
    }

    // TODO: replace with password-policy-aware generation when that module exists
    public String generateSuggestedPassword() {

//        if (useFixedSuggestedPassword) {
//            return "123456";
//        }

        // Generates a password that satisfies common policy requirements:
        // uppercase, lowercase, digit, special char, minimum 12 length
        // Policy-aware generation comes later when password policy module exists
        String upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        String lower = "abcdefghijklmnopqrstuvwxyz";
        String digits = "0123456789";
        String special = "!@#$%^&*";
        String all = upper + lower + digits + special;

        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder();

        // Guarantee at least one of each required type
        password.append(upper.charAt(random.nextInt(upper.length())));
        password.append(lower.charAt(random.nextInt(lower.length())));
        password.append(digits.charAt(random.nextInt(digits.length())));
        password.append(special.charAt(random.nextInt(special.length())));

        // Fill remaining length
        for (int i = 4; i < 12; i++) {
            password.append(all.charAt(random.nextInt(all.length())));
        }

        // Shuffle so guaranteed chars aren't always at the start
        List<Character> chars = new ArrayList<>();
        for (char c : password.toString().toCharArray()) {
            chars.add(c);
        }
        Collections.shuffle(chars, random);

        StringBuilder result = new StringBuilder();
        for (char c : chars) {
            result.append(c);
        }

        return result.toString();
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
        return userMapper.toResponse(withBruteForceStatus(keycloakSyncService.getUser(keycloakId)));
    }

    // API may pass this as `id`, but it is treated as Keycloak user id.
    // Option B in Keycloak-only mode = disable in Keycloak.
//    @Transactional
//    public void disableUser(String keycloakId) {
//        KeycloakUserRepresentation user = keycloakSyncService.getUser(keycloakId);
//
//        if (Boolean.FALSE.equals(user.getEnabled())) {
//            throw new IllegalStateException("User is already inactive: " + user.getUsername());
//        }
//
//        keycloakSyncService.disableUser(keycloakId);
//    }

    @Transactional
    public void updateUserStatus(String keycloakId, boolean enabled) {
        KeycloakUserRepresentation user = keycloakSyncService.getUser(keycloakId);

        if (enabled && Boolean.FALSE.equals(user.getEnabled())) {
            keycloakSyncService.updateUserStatus(keycloakId, true);
        } else if (!enabled && Boolean.TRUE.equals(user.getEnabled())) {
            keycloakSyncService.updateUserStatus(keycloakId, false);
        } else {
            throw new IllegalStateException("User is already " + (enabled ? "active" : "inactive") + ": " + user.getUsername());
        }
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

    /* private void ensureNoKeycloakDuplicate(String username, String email, String mobileNumber) {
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
    } */

    private void ensureNoKeycloakDuplicate(String username,
                                           String email,
                                           String mobileNumber) {
        if (username != null && keycloakSyncService.existsByUsername(username)) {
            throw new DuplicateResourceException(
                    "Username already exists: " + username);
        }
        if (email != null && keycloakSyncService.existsByEmail(email)) {
            throw new DuplicateResourceException(
                    "Email already exists: " + email);
        }
        if (mobileNumber != null && keycloakSyncService.existsByMobileNumber(mobileNumber)) {
            throw new DuplicateResourceException(
                    "Mobile number already exists: " + mobileNumber);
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

    private KeycloakUserRepresentation withBruteForceStatus(KeycloakUserRepresentation user) {
        try {
            Map<String, Object> status = keycloakSyncService.getUserBruteForceStatus(user.getId());
            user.setBruteForceStatus(status);
        } catch (Exception ignored) {
            // brute force API unavailable — return user without it
        }
        return user;
    }

    private boolean hasAnyPatchField(UpdateUserRequest request) {
        return request.getUsername() != null
                || request.getEmail() != null
                || request.getFirstName() != null
                || request.getLastName() != null
                || request.getIsActive() != null;
    }
}
