package com.era.ums.modules.auth.mapper;

import com.era.ums.modules.auth.dto.CurrentUserResponse;
import com.era.ums.shared.auth.CurrentUser;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    public CurrentUserResponse toCurrentUserResponse(CurrentUser user) {
        return CurrentUserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .isActive(user.getIsActive())
                .createdAt(user.getCreatedAt())
                .build();
    }

    /*
     * LEGACY DB-BASED MAPPING (inactive)
     *
     * public CurrentUserResponse toCurrentUserResponse(User user) {
     *     return CurrentUserResponse.builder()
     *             .id(user.getId())
     *             .username(user.getUsername())
     *             .email(user.getEmail())
     *             .firstName(user.getFirstName())
     *             .lastName(user.getLastName())
     *             .keycloakId(user.getKeycloakId())
     *             .isActive(user.getIsActive())
     *             .syncStatus(user.getSyncStatus())
     *             .createdAt(user.getCreatedAt())
     *             .build();
     * }
     */
}
