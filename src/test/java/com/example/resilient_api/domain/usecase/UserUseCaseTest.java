package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.User;
import com.example.resilient_api.domain.spi.UserPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserUseCaseTest {

    private static final String MESSAGE_ID = "msg-123";
    private static final String USER_NAME = "Juan Perez";
    private static final String USER_EMAIL = "juan@example.com";

    @Mock
    private UserPersistencePort userPersistencePort;

    @InjectMocks
    private UserUseCase userUseCase;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User(1L, USER_NAME, USER_EMAIL);
    }

    @Test
    void debeRegistrarUsuarioCuandoElCorreoNoExiste() {
        // Given
        when(userPersistencePort.existByEmail(USER_EMAIL)).thenReturn(Mono.just(false));
        when(userPersistencePort.save(user)).thenReturn(Mono.just(user));

        // When
        Mono<User> result = userUseCase.registerUser(user, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectNext(user)
                .verifyComplete();

        verify(userPersistencePort, times(1)).existByEmail(USER_EMAIL);
        verify(userPersistencePort, times(1)).save(user);
        verifyNoMoreInteractions(userPersistencePort);
    }

    @Test
    void debeRetornarBusinessExceptionCuandoElCorreoYaExiste() {
        // Given
        when(userPersistencePort.existByEmail(USER_EMAIL)).thenReturn(Mono.just(true));

        // When
        Mono<User> result = userUseCase.registerUser(user, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> {
                    assert error instanceof BusinessException;
                    BusinessException businessException = (BusinessException) error;
                    org.junit.jupiter.api.Assertions.assertEquals(TechnicalMessage.USER_ALREADY_EXISTS, businessException.getTechnicalMessage());
                    org.junit.jupiter.api.Assertions.assertEquals(TechnicalMessage.USER_ALREADY_EXISTS.getMessage(), businessException.getMessage());
                })
                .verify();

        verify(userPersistencePort, times(1)).existByEmail(USER_EMAIL);
        verifyNoMoreInteractions(userPersistencePort);
    }

    @Test
    void debePropagarElErrorCuandoFallaLaConsultaDeExistencia() {
        // Given
        RuntimeException expectedError = new RuntimeException("boom");
        when(userPersistencePort.existByEmail(USER_EMAIL)).thenReturn(Mono.error(expectedError));

        // When
        Mono<User> result = userUseCase.registerUser(user, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> org.junit.jupiter.api.Assertions.assertSame(expectedError, error))
                .verify();

        verify(userPersistencePort, times(1)).existByEmail(USER_EMAIL);
        verifyNoMoreInteractions(userPersistencePort);
    }
}