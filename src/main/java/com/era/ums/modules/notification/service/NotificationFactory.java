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
}
