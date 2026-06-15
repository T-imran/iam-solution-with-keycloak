package com.era.ums.modules.notification.service;

import com.era.ums.modules.notification.dto.NotificationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final EmailSender emailSender;


    public void sendEmail(NotificationMessage message) {
//        System.out.println("[EMAIL] to=" + message.getDestination()
//                + " subject=" + message.getSubject()
//                + " body=" + message.getBody());
        emailSender.send(message.getDestination(), message.getSubject(), message.getBody());
    }

    public void sendSms(NotificationMessage message) {
        System.out.println("[SMS] to=" + message.getDestination()
                + " body=" + message.getBody());
    }
}
