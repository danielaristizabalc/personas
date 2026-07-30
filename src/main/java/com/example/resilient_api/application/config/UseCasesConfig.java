package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.spi.BootcampValidatorGateway;
import com.example.resilient_api.domain.spi.ReportRegistrationGateway;
import com.example.resilient_api.domain.spi.UserPersistencePort;
import com.example.resilient_api.domain.spi.UserBootcampPersistencePort;
import com.example.resilient_api.domain.usecase.BootcampEnrollmentUseCase;
import com.example.resilient_api.domain.usecase.UserUseCase;
import com.example.resilient_api.domain.api.UserServicePort;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.UserPersistenceAdapter;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.UserBootcampPersistenceAdapter;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper.UserEntityMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper.UserBootcampMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.UserRepository;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.UserBootcampRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class UseCasesConfig {
        private final UserRepository userRepository;
        private final UserEntityMapper userEntityMapper;
        private final UserBootcampRepository userBootcampRepository;
        private final UserBootcampMapper userBootcampMapper;

        @Bean
        public UserPersistencePort usersPersistencePort() {
                return new UserPersistenceAdapter(userRepository,userEntityMapper);
        }

        @Bean
        public UserBootcampPersistencePort userBootcampPersistencePort() {
                return new UserBootcampPersistenceAdapter(userBootcampRepository, userBootcampMapper);
        }

        @Bean
        public UserServicePort usersServicePort(UserPersistencePort usersPersistencePort){
                return new UserUseCase(usersPersistencePort);
        }

        @Bean
        public BootcampEnrollmentUseCase bootcampEnrollmentUseCase(UserPersistencePort usersPersistencePort,
                                                                   UserBootcampPersistencePort userBootcampPersistencePort,
                                                                   BootcampValidatorGateway bootcampValidatorGateway,
                                                                   ReportRegistrationGateway reportRegistrationGateway) {
                return new BootcampEnrollmentUseCase(usersPersistencePort, userBootcampPersistencePort, bootcampValidatorGateway, reportRegistrationGateway);
        }
}
