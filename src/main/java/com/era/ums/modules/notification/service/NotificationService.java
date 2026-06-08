package com.era.ums.modules.notification.service;

import com.era.ums.modules.notification.dto.NotificationMessage;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    public void sendEmail(NotificationMessage message) {
        System.out.println("[EMAIL] to=" + message.getDestination()
                + " subject=" + message.getSubject()
                + " body=" + message.getBody());
    }

    public void sendSms(NotificationMessage message) {
        System.out.println("[SMS] to=" + message.getDestination()
                + " body=" + message.getBody());
    }
}
