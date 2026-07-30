package com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository;

import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.UserBootcampEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UserBootcampRepository extends ReactiveCrudRepository<UserBootcampEntity, Long> {

    Mono<Long> countByUserId(Long userId);

    Flux<UserBootcampEntity> findByUserId(Long userId);

    Mono<Boolean> existsByUserIdAndBootcampId(Long userId, Long bootcampId);
}