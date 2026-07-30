package com.example.resilient_api.domain.model;

import java.time.LocalDateTime;

public record UserBootcamp(Long id, Long userId, Long bootcampId, LocalDateTime createdAt) {
}