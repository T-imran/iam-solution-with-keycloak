package com.era.ums.modules.auth.service;

import com.era.ums.modules.users.service.UserService;
import com.era.ums.shared.auth.CurrentUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserResolver {

    private final UserService userService;

    public CurrentUserResolver(UserService userService) {
        this.userService = userService;
    }

    public CurrentUser resolveFromJwt(Jwt jwt) {
        return userService.resolveCurrentUserByKeycloakId(jwt.getSubject());
    }
}
