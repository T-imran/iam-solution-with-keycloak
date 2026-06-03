package com.era.ums.modules.users.mapper;

import com.era.ums.shared.enums.SyncStatus;
import com.era.ums.modules.users.domain.User;
import com.era.ums.modules.users.dto.CreateUserRequest;
import com.era.ums.modules.users.dto.UserResponse;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toEntity(CreateUserRequest request) {
        return User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .isActive(true)
                .syncStatus(SyncStatus.PENDING)
                .build();
    }

    public UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .keycloakId(user.getKeycloakId())
                .isActive(user.getIsActive())
                .syncStatus(user.getSyncStatus())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}

