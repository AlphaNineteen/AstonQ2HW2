package com.example.notificationservice;

import com.example.notificationservice.service.EmailNotificationService;
import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetup;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EmailNotificationIntegrationTest {

    static final GreenMail greenMail = new GreenMail(new ServerSetup(0, "127.0.0.1", "smtp"));

    static {
        greenMail.start();
    }

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", () -> "127.0.0.1");
        registry.add("spring.mail.port", () -> greenMail.getSmtp().getPort());
        registry.add("spring.kafka.consumer.group-id", () -> "notification-test-group");
    }

    @Autowired
    EmailNotificationService emailNotificationService;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    KafkaTemplate<Object, Object> kafkaTemplate;

    private Optional<MimeMessage> messageTo(String recipient) {
        return Arrays.stream(greenMail.getReceivedMessages())
                .filter(m -> {
                    try {
                        return Arrays.stream(m.getAllRecipients())
                                .anyMatch(a -> a.toString().equals(recipient));
                    } catch (MessagingException e) {
                        return false;
                    }
                })
                .findFirst();
    }

    // GreenMailUtil.getBody() возвращает сырое содержимое с base64-кодировкой,
    // поэтому декодируем через JavaMail
    private String bodyOf(MimeMessage msg) throws MessagingException, IOException {
        return (String) msg.getContent();
    }

    @Test
    void serviceSendsCreatedEmail() throws Exception {
        emailNotificationService.sendAccountCreatedEmail("svc-created@test.local");

        Awaitility.await().atMost(Duration.ofSeconds(5))
                .until(() -> messageTo("svc-created@test.local").isPresent());

        MimeMessage msg = messageTo("svc-created@test.local").orElseThrow();
        assertThat(msg.getSubject()).isEqualTo("Аккаунт создан");
        assertThat(bodyOf(msg)).contains("успешно создан");
    }

    @Test
    void serviceSendsDeletedEmail() throws Exception {
        emailNotificationService.sendAccountDeletedEmail("svc-deleted@test.local");

        Awaitility.await().atMost(Duration.ofSeconds(5))
                .until(() -> messageTo("svc-deleted@test.local").isPresent());

        MimeMessage msg = messageTo("svc-deleted@test.local").orElseThrow();
        assertThat(msg.getSubject()).isEqualTo("Аккаунт удалён");
        assertThat(bodyOf(msg)).contains("аккаунт был удалён");
    }

    @Test
    void restApiSendsCreatedEmail() throws Exception {
        mockMvc.perform(post("/api/notify")
                        .contentType("application/json")
                        .content("{\"email\":\"rest-created@test.local\",\"operation\":\"CREATED\"}"))
                .andExpect(status().isOk());

        Awaitility.await().atMost(Duration.ofSeconds(5))
                .until(() -> messageTo("rest-created@test.local").isPresent());

        MimeMessage msg = messageTo("rest-created@test.local").orElseThrow();
        assertThat(msg.getSubject()).isEqualTo("Аккаунт создан");
    }

    @Test
    void restApiRejectsUnknownOperation() throws Exception {
        mockMvc.perform(post("/api/notify")
                        .contentType("application/json")
                        .content("{\"email\":\"x@test.local\",\"operation\":\"UPDATED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void kafkaCreatedEventTriggersEmail() throws Exception {
        // шлём сырую JSON-строку — ровно тот же вид, что публикует user-service
        kafkaTemplate.send("user-events-topic",
                "{\"email\":\"kafka-created@test.local\",\"operation\":\"CREATED\"}");

        Awaitility.await().atMost(Duration.ofSeconds(15))
                .until(() -> messageTo("kafka-created@test.local").isPresent());

        MimeMessage msg = messageTo("kafka-created@test.local").orElseThrow();
        assertThat(bodyOf(msg)).contains("успешно создан");
    }
}