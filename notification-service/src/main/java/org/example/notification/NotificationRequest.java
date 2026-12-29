package org.example.notification;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record NotificationRequest(@NotBlank @Email String email,
                                  @NotBlank @Pattern(regexp = "(?i)CREATED|DELETED") String operation) {
}
