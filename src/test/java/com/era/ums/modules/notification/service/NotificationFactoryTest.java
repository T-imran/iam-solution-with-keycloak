package com.era.ums.modules.notification.service;

import com.era.ums.modules.notification.dto.NotificationMessage;
import com.era.ums.modules.notification.dto.NotificationType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("NotificationFactory")
class NotificationFactoryTest {

    // No Spring context — NotificationFactory has no dependencies
    private final NotificationFactory factory = new NotificationFactory();

    // ---------------------------------------------------------------
    // forgotPasswordOtp
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("forgotPasswordOtp")
    class ForgotPasswordOtp {

        @Test
        @DisplayName("should set correct type, destination and subject")
        void shouldSetTypeDestinationSubject() {
            NotificationMessage msg = factory.forgotPasswordOtp("ahmed@era.com", "654321");

            assertThat(msg.getType()).isEqualTo(NotificationType.FORGOT_PASSWORD_OTP);
            assertThat(msg.getDestination()).isEqualTo("ahmed@era.com");
            assertThat(msg.getSubject()).isEqualTo("Password Reset OTP");
        }

        @Test
        @DisplayName("should include the OTP value in the message body")
        void shouldIncludeOtpInBody() {
            NotificationMessage msg = factory.forgotPasswordOtp("ahmed@era.com", "654321");

            assertThat(msg.getBody()).contains("654321");
        }

        @Test
        @DisplayName("should mention the expiry duration in the body")
        void shouldMentionExpiryInBody() {
            NotificationMessage msg = factory.forgotPasswordOtp("ahmed@era.com", "654321");

            assertThat(msg.getBody()).containsIgnoringCase("5 minutes");
        }
    }

    // ---------------------------------------------------------------
    // temporaryPassword
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("temporaryPassword")
    class TemporaryPassword {

        @Test
        @DisplayName("should set correct type, destination and subject")
        void shouldSetTypeDestinationSubject() {
            NotificationMessage msg = factory.temporaryPassword("ahmed@era.com", "Temp@1234");

            assertThat(msg.getType()).isEqualTo(NotificationType.TEMPORARY_PASSWORD);
            assertThat(msg.getDestination()).isEqualTo("ahmed@era.com");
            assertThat(msg.getSubject()).isEqualTo("Temporary Password");
        }

        @Test
        @DisplayName("should include the temporary password in the body")
        void shouldIncludeTempPasswordInBody() {
            NotificationMessage msg = factory.temporaryPassword("ahmed@era.com", "Temp@1234");

            assertThat(msg.getBody()).contains("Temp@1234");
        }
    }

    // ---------------------------------------------------------------
    // newDeviceLogin
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("newDeviceLogin")
    class NewDeviceLogin {

        @Test
        @DisplayName("should set correct type, destination and subject")
        void shouldSetTypeDestinationSubject() {
            NotificationMessage msg = factory.newDeviceLogin("ahmed@era.com", "10.0.0.1", "device-uuid-abc");

            assertThat(msg.getType()).isEqualTo(NotificationType.NEW_DEVICE_LOGIN);
            assertThat(msg.getDestination()).isEqualTo("ahmed@era.com");
            assertThat(msg.getSubject()).isEqualTo("New device login detected");
        }

        @Test
        @DisplayName("should include IP address and device ID in the body")
        void shouldIncludeIpAndDeviceIdInBody() {
            NotificationMessage msg = factory.newDeviceLogin("ahmed@era.com", "10.0.0.1", "device-uuid-abc");

            assertThat(msg.getBody()).contains("10.0.0.1");
            assertThat(msg.getBody()).contains("device-uuid-abc");
        }

        @Test
        @DisplayName("should show 'unknown' in body when IP address is null")
        void shouldShowUnknownWhenIpIsNull() {
            NotificationMessage msg = factory.newDeviceLogin("ahmed@era.com", null, "device-uuid-abc");

            assertThat(msg.getBody()).containsIgnoringCase("unknown");
        }

        @Test
        @DisplayName("should advise to change password if activity is unrecognized")
        void shouldAdvisePasswordChangeInBody() {
            NotificationMessage msg = factory.newDeviceLogin("ahmed@era.com", "10.0.0.1", "device-uuid-abc");

            assertThat(msg.getBody()).containsIgnoringCase("change your password");
        }
    }

    // ---------------------------------------------------------------
    // passwordResetOtp
    // ---------------------------------------------------------------

    @Nested
    @DisplayName("passwordResetOtp")
    class PasswordResetOtp {

        @Test
        @DisplayName("should set correct type, destination and subject")
        void shouldSetTypeDestinationSubject() {
            NotificationMessage msg = factory.passwordResetOtp("ahmed@era.com", "112233");

            assertThat(msg.getType()).isEqualTo(NotificationType.PASSWORD_RESET_OTP);
            assertThat(msg.getDestination()).isEqualTo("ahmed@era.com");
            assertThat(msg.getSubject()).isEqualTo("Password Reset OTP");
        }

        @Test
        @DisplayName("should include the OTP value in the body")
        void shouldIncludeOtpInBody() {
            NotificationMessage msg = factory.passwordResetOtp("ahmed@era.com", "112233");

            assertThat(msg.getBody()).contains("112233");
        }
    }
}
