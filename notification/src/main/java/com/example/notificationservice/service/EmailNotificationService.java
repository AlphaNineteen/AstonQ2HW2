package com.example.notificationservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailNotificationService(JavaMailSender mailSender,
                                    @Value("${app.mail.from:no-reply@example.com}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendAccountCreatedEmail(String toEmail) {
        sendEmail(toEmail,
                "Аккаунт создан",
                "Здравствуйте! Ваш аккаунт на сайте ваш сайт был успешно создан.");
    }

    public void sendAccountDeletedEmail(String toEmail) {
        sendEmail(toEmail,
                "Аккаунт удалён",
                "Здравствуйте! Ваш аккаунт был удалён.");
    }

    private void sendEmail(String toEmail, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(toEmail);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
        log.info("Email sent to {} with subject '{}'", toEmail, subject);
    }
}