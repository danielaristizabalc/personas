package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.model.UserBootcamp;
import com.example.resilient_api.domain.spi.UserBootcampPersistencePort;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper.UserBootcampMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.UserBootcampRepository;
import lombok.AllArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@AllArgsConstructor
public class UserBootcampPersistenceAdapter implements UserBootcampPersistencePort {

    private final UserBootcampRepository userBootcampRepository;
    private final UserBootcampMapper userBootcampMapper;

    @Override
    public Mono<Long> countByUserId(Long userId) {
        return userBootcampRepository.countByUserId(userId);
    }

    @Override
    public Flux<UserBootcamp> findByUserId(Long userId) {
        return userBootcampRepository.findByUserId(userId)
                .map(userBootcampMapper::toModel);
    }

    @Override
    public Mono<Boolean> existsByUserIdAndBootcampId(Long userId, Long bootcampId) {
        return userBootcampRepository.existsByUserIdAndBootcampId(userId, bootcampId);
    }

    @Override
    public Flux<UserBootcamp> saveAll(List<UserBootcamp> userBootcamps) {
        return userBootcampRepository.saveAll(userBootcamps.stream()
                        .map(userBootcampMapper::toEntity)
                        .toList())
                .map(userBootcampMapper::toModel);
    }
}