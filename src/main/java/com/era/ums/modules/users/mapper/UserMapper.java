package com.era.ums.modules.users.mapper;

import com.era.ums.infrastructure.keycloak.dto.KeycloakUserRepresentation;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UserResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class UserMapper {

    public UserResponse toResponse(KeycloakUserRepresentation user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .mobileNumber(readMobileNumber(user))
                .isActive(user.getEnabled())
                .forceChangePassword(hasUpdatePasswordRequiredAction(user))
                .createdAt(toInstant(user.getCreatedTimestamp()))
                .updatedAt(null)
                .build();
    }

    private Instant toInstant(Long timestamp) {
        return timestamp == null ? null : Instant.ofEpochMilli(timestamp);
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

    private boolean hasUpdatePasswordRequiredAction(KeycloakUserRepresentation user) {
        return user.getRequiredActions() != null && user.getRequiredActions().contains("UPDATE_PASSWORD");
    }

    public UserResponse toResponseFromRequest(CreateUserRequest request, String keycloakId) {
        return UserResponse.builder()
                .id(keycloakId)
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .mobileNumber(request.getMobileNumber())
                .isActive(true)
                .forceChangePassword(true)
                .createdAt(Instant.now())
                .build();
    }

    /*
     * LEGACY DB-BASED MAPPING (kept for reference only)
     *
     * public User toEntity(CreateUserRequest request) {
     *     return User.builder()
     *             .username(request.getUsername())
     *             .email(request.getEmail())
     *             .firstName(request.getFirstName())
     *             .lastName(request.getLastName())
     *             .isActive(true)
     *             .syncStatus(SyncStatus.PENDING)
     *             .build();
     * }
     *
     * public UserResponse toResponse(User user) { ... }
     */
}
