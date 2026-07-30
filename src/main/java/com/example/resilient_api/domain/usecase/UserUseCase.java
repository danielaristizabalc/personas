package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.User;
import com.example.resilient_api.domain.spi.UserPersistencePort;
import com.example.resilient_api.domain.api.UserServicePort;
import reactor.core.publisher.Mono;

public class UserUseCase implements UserServicePort {

    private final UserPersistencePort userPersistencePort;

    public UserUseCase(UserPersistencePort userPersistencePort) {
        this.userPersistencePort = userPersistencePort;
    }

    @Override
    public Mono<User> registerUser(User user, String messageId) {
        return userPersistencePort.existByEmail(user.email())
                .flatMap(exists -> exists
                        ? Mono.error(new BusinessException(TechnicalMessage.USER_ALREADY_EXISTS))
                        : userPersistencePort.save(user));
    }

}
