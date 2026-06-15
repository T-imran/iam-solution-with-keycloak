package com.era.ums.modules.notification.service;

public interface EmailSender {

    void send(String to, String subject, String body);

}
