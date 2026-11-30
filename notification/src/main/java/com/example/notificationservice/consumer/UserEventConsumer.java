package com.example.notificationservice.consumer;

import com.example.notificationservice.dto.UserEvent;
import com.example.notificationservice.service.EmailNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class UserEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(UserEventConsumer.class);

    private final EmailNotificationService emailNotificationService;

    public UserEventConsumer(EmailNotificationService emailNotificationService) {
        this.emailNotificationService = emailNotificationService;
    }

    @KafkaListener(topics = "user-events-topic", groupId = "notification-group")
    public void handle(UserEvent event) {
        log.info("Received event: {}", event);

        switch (event.operation()) {
            case "CREATED" -> emailNotificationService.sendAccountCreatedEmail(event.email());
            case "DELETED" -> emailNotificationService.sendAccountDeletedEmail(event.email());
            default -> log.warn("Unknown operation: {}", event.operation());
        }
    }
}