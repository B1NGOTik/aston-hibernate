package org.example.dto;

import java.time.Instant;

public record UserDto(Long userId, String name, int age, String email, Instant createdAt) {
}
