package com.example.notificationservice.api;

import com.example.notificationservice.dto.NotificationRequest;
import com.example.notificationservice.service.EmailNotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class NotificationController {

    private static final Logger log = LoggerFactory.getLogger(NotificationController.class);

    private final EmailNotificationService emailNotificationService;

    public NotificationController(EmailNotificationService emailNotificationService) {
        this.emailNotificationService = emailNotificationService;
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("notification-service is up");
    }

    @PostMapping("/notify")
    public ResponseEntity<String> notify(@RequestBody NotificationRequest request) {
        log.info("Manual notification request: {}", request);

        if (request.email() == null || request.email().isBlank()) {
            return ResponseEntity.badRequest().body("email is required");
        }
        switch (request.operation() == null ? "" : request.operation()) {
            case "CREATED" -> emailNotificationService.sendAccountCreatedEmail(request.email());
            case "DELETED" -> emailNotificationService.sendAccountDeletedEmail(request.email());
            default -> {
                return ResponseEntity.badRequest().body("operation must be CREATED or DELETED");
            }
        }
        return ResponseEntity.ok("Notification sent to " + request.email());
    }
}