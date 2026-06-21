package com.era.ums.modules.notification.service;

import com.era.ums.modules.notification.dto.NotificationMessage;
import com.era.ums.modules.notification.dto.NotificationType;
import org.springframework.stereotype.Component;

@Component
public class NotificationFactory {


    public NotificationMessage forgotPasswordOtp(
            String email,
            String otp
    ) {

        return NotificationMessage.builder()
                .type(NotificationType.FORGOT_PASSWORD_OTP)
                .destination(email)
                .subject("Password Reset OTP")
                .body("""
                        Your password reset OTP is: %s
                        
                        This OTP will expire in 5 minutes.
                        """.formatted(otp))
                .build();
    }

    public NotificationMessage temporaryPassword(
            String email,
            String tempPassword
    ) {

        return NotificationMessage.builder()
                .type(NotificationType.TEMPORARY_PASSWORD)
                .destination(email)
                .subject("Temporary Password")
                .body("""
                        Your temporary password is: %s
                        
                        Please change it after login.
                        """.formatted(tempPassword))
                .build();
    }


    public NotificationMessage passwordResetOtp(
            String email,
            String otp
    ) {

        return NotificationMessage.builder()
                .type(NotificationType.PASSWORD_RESET_OTP)
                .destination(email)
                .subject("Password Reset OTP")
                .body("""
                        Your password reset OTP is: %s

                        This OTP will expire in 5 minutes.
                        """.formatted(otp))
                .build();
    }

    public NotificationMessage newDeviceLogin(String email, String ipAddress, String deviceId) {
        return NotificationMessage.builder()
                .type(NotificationType.NEW_DEVICE_LOGIN)
                .destination(email)
                .subject("New device login detected")
                .body("""
                        A login was detected from a new device on your account.

                        IP Address : %s
                        Device ID  : %s

                        If this was you, no action is needed.
                        If you don't recognize this activity, please change your password immediately.
                        """.formatted(
                        ipAddress != null ? ipAddress : "unknown",
                        deviceId))
                .build();
    }
}
