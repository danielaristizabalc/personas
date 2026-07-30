package com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Table("user_bootcamp")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserBootcampEntity {
    @Id
    private Long id;
    private Long userId;
    private Long bootcampId;
    private LocalDateTime createdAt;
}