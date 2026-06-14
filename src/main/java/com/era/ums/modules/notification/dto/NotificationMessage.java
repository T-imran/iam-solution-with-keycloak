package com.era.ums.modules.notification.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationMessage {

    private NotificationType type;
    private String destination;
    private String subject;
    private String body;
}
