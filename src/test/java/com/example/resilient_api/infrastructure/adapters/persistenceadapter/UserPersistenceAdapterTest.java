package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.model.User;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.UserEntity;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper.UserEntityMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserPersistenceAdapterTest {

    private static final Long USER_ID = 10L;
    private static final String USER_NAME = "Juan Perez";
    private static final String USER_EMAIL = "juan@example.com";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserEntityMapper userEntityMapper;

    @InjectMocks
    private UserPersistenceAdapter userPersistenceAdapter;

    private User user;
    private UserEntity userEntity;

    @BeforeEach
    void setUp() {
        user = new User(USER_ID, USER_NAME, USER_EMAIL);
        userEntity = new UserEntity(USER_ID, USER_NAME, USER_EMAIL);
    }

    @Test
    void debeGuardarUsuarioYRetornarElModeloConvertido() {
        // Given
        UserEntity entityToSave = new UserEntity(null, USER_NAME, USER_EMAIL);
        UserEntity persistedEntity = new UserEntity(USER_ID, USER_NAME, USER_EMAIL);

        when(userEntityMapper.toEntity(user)).thenReturn(entityToSave);
        when(userRepository.save(entityToSave)).thenReturn(Mono.just(persistedEntity));
        when(userEntityMapper.toModel(persistedEntity)).thenReturn(user);

        ArgumentCaptor<UserEntity> entityCaptor = ArgumentCaptor.forClass(UserEntity.class);

        // When
        Mono<User> result = userPersistenceAdapter.save(user);

        // Then
        StepVerifier.create(result)
                .expectNext(user)
                .verifyComplete();

        verify(userEntityMapper, times(1)).toEntity(user);
        verify(userRepository, times(1)).save(entityCaptor.capture());
        verify(userEntityMapper, times(1)).toModel(persistedEntity);
        assertEquals(entityToSave, entityCaptor.getValue());
        verifyNoMoreInteractions(userRepository, userEntityMapper);
    }

    @Test
    void debeRetornarTrueCuandoElCorreoExiste() {
        // Given
        UserEntity foundEntity = new UserEntity(USER_ID, USER_NAME, USER_EMAIL);
        when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Mono.just(foundEntity));
        when(userEntityMapper.toModel(foundEntity)).thenReturn(user);

        // When
        Mono<Boolean> result = userPersistenceAdapter.existByEmail(USER_EMAIL);

        // Then
        StepVerifier.create(result)
                .expectNext(true)
                .verifyComplete();

        verify(userRepository, times(1)).findByEmail(USER_EMAIL);
        verify(userEntityMapper, times(1)).toModel(foundEntity);
        verifyNoMoreInteractions(userRepository, userEntityMapper);
    }

    @Test
    void debeRetornarFalseCuandoElCorreoNoExiste() {
        // Given
        when(userRepository.findByEmail(USER_EMAIL)).thenReturn(Mono.empty());

        // When
        Mono<Boolean> result = userPersistenceAdapter.existByEmail(USER_EMAIL);

        // Then
        StepVerifier.create(result)
                .expectNext(false)
                .verifyComplete();

        verify(userRepository, times(1)).findByEmail(USER_EMAIL);
        verifyNoInteractions(userEntityMapper);
        verifyNoMoreInteractions(userRepository);
    }

    @Test
    void debeDelegarExistePorIdAlRepositorio() {
        // Given
        when(userRepository.existsById(USER_ID)).thenReturn(Mono.just(true));

        // When
        Mono<Boolean> result = userPersistenceAdapter.existsById(USER_ID);

        // Then
        StepVerifier.create(result)
                .expectNext(true)
                .verifyComplete();

        verify(userRepository, times(1)).existsById(USER_ID);
        verifyNoMoreInteractions(userRepository);
        verifyNoInteractions(userEntityMapper);
    }

    @Test
    void debeRetornarUsuarioCuandoExistePorId() {
        // Given
        when(userRepository.findById(USER_ID)).thenReturn(Mono.just(userEntity));
        when(userEntityMapper.toModel(userEntity)).thenReturn(user);

        // When
        Mono<User> result = userPersistenceAdapter.findById(USER_ID);

        // Then
        StepVerifier.create(result)
                .expectNext(user)
                .verifyComplete();

        verify(userRepository, times(1)).findById(USER_ID);
        verify(userEntityMapper, times(1)).toModel(userEntity);
        verifyNoMoreInteractions(userRepository, userEntityMapper);
    }

    @Test
    void debePropagarVacioCuandoNoExisteUsuarioPorId() {
        // Given
        when(userRepository.findById(USER_ID)).thenReturn(Mono.empty());

        // When
        Mono<User> result = userPersistenceAdapter.findById(USER_ID);

        // Then
        StepVerifier.create(result)
                .verifyComplete();

        verify(userRepository, times(1)).findById(USER_ID);
        verifyNoInteractions(userEntityMapper);
        verifyNoMoreInteractions(userRepository);
    }
}