package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.UserBootcamp;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface UserBootcampPersistencePort {

    Mono<Long> countByUserId(Long userId);

    Flux<UserBootcamp> findByUserId(Long userId);

    Mono<Boolean> existsByUserIdAndBootcampId(Long userId, Long bootcampId);

    Flux<UserBootcamp> saveAll(List<UserBootcamp> userBootcamps);
}