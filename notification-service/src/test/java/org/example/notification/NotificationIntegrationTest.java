package org.example.notification;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.ServerSetup;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.util.Properties;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "notification.mail.from=no-reply@example.com",
        "notification.mail.site-name=ваш сайт"
})
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = "user-lifecycle-events", brokerProperties = "port=0")
class NotificationIntegrationTest {
    private static final GreenMail SMTP = new GreenMail(new ServerSetup(0, "127.0.0.1", ServerSetup.PROTOCOL_SMTP));
    static { SMTP.start(); }

    @Autowired MockMvc mockMvc;
    @org.springframework.beans.factory.annotation.Value("${spring.embedded.kafka.brokers}")
    String kafkaBrokers;

    @DynamicPropertySource
    static void smtpProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mail.host", () -> "127.0.0.1");
        registry.add("spring.mail.port", () -> SMTP.getSmtp().getPort());
    }

    @AfterAll
    static void stopSmtp() { SMTP.stop(); }

    @BeforeEach
    void clearInbox() throws Exception { SMTP.purgeEmailFromAllMailboxes(); }

    @Test
    void apiSendsAccountCreatedEmail() throws Exception {
        mockMvc.perform(post("/api/notifications").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"created@example.com\",\"operation\":\"CREATED\"}"))
                .andExpect(status().isAccepted());

        MimeMessage[] messages = SMTP.getReceivedMessages();
        assertEquals(1, messages.length);
        assertEquals("created@example.com", messages[0].getAllRecipients()[0].toString());
        assertEquals("Здравствуйте! Ваш аккаунт на сайте ваш сайт был успешно создан.",
                messages[0].getContent().toString().trim());
    }

    @Test
    void kafkaEventSendsAccountDeletedEmail() throws Exception {
        Properties producerProperties = new Properties();
        producerProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaBrokers);
        producerProperties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProperties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        try (KafkaProducer<String, String> producer = new KafkaProducer<>(producerProperties)) {
            producer.send(new ProducerRecord<>("user-lifecycle-events", "deleted@example.com",
                    "{\"operation\":\"DELETED\",\"email\":\"deleted@example.com\"}"))
                    .get(10, TimeUnit.SECONDS);
        }

        org.junit.jupiter.api.Assertions.assertTrue(SMTP.waitForIncomingEmail(10_000, 1));
        MimeMessage[] messages = SMTP.getReceivedMessages();
        assertEquals(1, messages.length);
        assertEquals("deleted@example.com", messages[0].getAllRecipients()[0].toString());
        assertEquals("Здравствуйте! Ваш аккаунт был удалён.", messages[0].getContent().toString().trim());
    }
}
