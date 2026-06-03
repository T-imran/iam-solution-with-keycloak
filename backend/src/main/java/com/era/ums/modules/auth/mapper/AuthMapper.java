package com.era.ums.modules.auth.mapper;

import com.era.ums.modules.auth.dto.CurrentUserResponse;
import com.era.ums.modules.users.domain.User;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    public CurrentUserResponse toCurrentUserResponse(User user) {
        return CurrentUserResponse.builder()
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
}

