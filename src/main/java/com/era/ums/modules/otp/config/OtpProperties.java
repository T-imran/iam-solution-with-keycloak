package com.era.ums.modules.otp.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "otp")
public class OtpProperties {

    private int expiryMinutes = 5;
    private int maxAttempts = 5;
    private int resetWindowMinutes = 10;
    private int length = 6;
    private int resendCooldownSeconds = 60;
    private int maxResendsPerHour = 5;
}
