package org.example.notification;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class UserLifecycleListener {
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public UserLifecycleListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "user-lifecycle-events")
    public void onUserLifecycle(String payload) {
        UserLifecycleEvent event = objectMapper.readValue(payload, UserLifecycleEvent.class);
        notificationService.send(event.email(), event.operation());
    }
}
