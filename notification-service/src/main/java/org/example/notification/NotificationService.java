package org.example.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class NotificationService {
    private final JavaMailSender mailSender;
    private final String from;
    private final String siteName;

    public NotificationService(JavaMailSender mailSender,
                               @Value("${notification.mail.from}") String from,
                               @Value("${notification.mail.site-name}") String siteName) {
        this.mailSender = mailSender;
        this.from = from;
        this.siteName = siteName;
    }

    public void send(String email, String operation) {
        String body = switch (operation.toUpperCase(Locale.ROOT)) {
            case "CREATED" -> "Здравствуйте! Ваш аккаунт на сайте " + siteName + " был успешно создан.";
            case "DELETED" -> "Здравствуйте! Ваш аккаунт был удалён.";
            default -> throw new IllegalArgumentException("Unsupported user operation: " + operation);
        };

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Уведомление об аккаунте");
        message.setText(body);
        mailSender.send(message);
    }
}
