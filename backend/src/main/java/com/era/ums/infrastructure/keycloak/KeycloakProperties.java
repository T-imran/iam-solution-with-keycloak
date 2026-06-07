package com.era.ums.infrastructure.keycloak;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "keycloak")
public class KeycloakProperties {

    private String authServerUrl;
    private String realm;
    private String scope = "openid profile email";
    private Admin admin = new Admin();

    @Getter
    @Setter
    public static class Admin {
        private String clientId;
        private String clientSecret;
    }
}

