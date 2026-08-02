package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.model.UserBootcamp;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.UserBootcampEntity;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper.UserBootcampMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.UserBootcampRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserBootcampPersistenceAdapterTest {

    private static final Long USER_ID = 10L;
    private static final Long BOOTCAMP_ID = 20L;

    @Mock
    private UserBootcampRepository userBootcampRepository;

    @Mock
    private UserBootcampMapper userBootcampMapper;

    @InjectMocks
    private UserBootcampPersistenceAdapter userBootcampPersistenceAdapter;

    private UserBootcamp userBootcamp;
    private UserBootcampEntity userBootcampEntity;

    @BeforeEach
    void setUp() {
        userBootcamp = new UserBootcamp(1L, USER_ID, BOOTCAMP_ID, LocalDateTime.of(2026, Month.AUGUST, 2, 10, 30));
        userBootcampEntity = new UserBootcampEntity(1L, USER_ID, BOOTCAMP_ID, LocalDateTime.of(2026, Month.AUGUST, 2, 10, 30));
    }

    @Test
    void debeDelegarElConteoDeInscripcionesPorUsuarioAlRepositorio() {
        // Given
        when(userBootcampRepository.countByUserId(USER_ID)).thenReturn(Mono.just(3L));

        // When
        Mono<Long> result = userBootcampPersistenceAdapter.countByUserId(USER_ID);

        // Then
        StepVerifier.create(result)
                .expectNext(3L)
                .verifyComplete();

        verify(userBootcampRepository, times(1)).countByUserId(USER_ID);
        verifyNoMoreInteractions(userBootcampRepository);
        verifyNoInteractions(userBootcampMapper);
    }

    @Test
    void debeRetornarBootcampsDelUsuarioCuandoExistenRegistros() {
        // Given
        when(userBootcampRepository.findByUserId(USER_ID)).thenReturn(Flux.just(userBootcampEntity));
        when(userBootcampMapper.toModel(userBootcampEntity)).thenReturn(userBootcamp);

        // When
        Flux<UserBootcamp> result = userBootcampPersistenceAdapter.findByUserId(USER_ID);

        // Then
        StepVerifier.create(result)
                .expectNext(userBootcamp)
                .verifyComplete();

        verify(userBootcampRepository, times(1)).findByUserId(USER_ID);
        verify(userBootcampMapper, times(1)).toModel(userBootcampEntity);
        verifyNoMoreInteractions(userBootcampRepository, userBootcampMapper);
    }

    @Test
    void debeRetornarFlujoVacioCuandoElUsuarioNoTieneInscripciones() {
        // Given
        when(userBootcampRepository.findByUserId(USER_ID)).thenReturn(Flux.empty());

        // When
        Flux<UserBootcamp> result = userBootcampPersistenceAdapter.findByUserId(USER_ID);

        // Then
        StepVerifier.create(result)
                .verifyComplete();

        verify(userBootcampRepository, times(1)).findByUserId(USER_ID);
        verifyNoInteractions(userBootcampMapper);
        verifyNoMoreInteractions(userBootcampRepository);
    }

    @Test
    void debeDelegarLaVerificacionDeExistenciaPorUsuarioYBootcampAlRepositorio() {
        // Given
        when(userBootcampRepository.existsByUserIdAndBootcampId(USER_ID, BOOTCAMP_ID)).thenReturn(Mono.just(true));

        // When
        Mono<Boolean> result = userBootcampPersistenceAdapter.existsByUserIdAndBootcampId(USER_ID, BOOTCAMP_ID);

        // Then
        StepVerifier.create(result)
                .expectNext(true)
                .verifyComplete();

        verify(userBootcampRepository, times(1)).existsByUserIdAndBootcampId(USER_ID, BOOTCAMP_ID);
        verifyNoMoreInteractions(userBootcampRepository);
        verifyNoInteractions(userBootcampMapper);
    }

    @Test
    void debeGuardarTodosLosBootcampsYRetornarLosModelosConvertidos() {
        // Given
        UserBootcamp firstBootcamp = new UserBootcamp(null, USER_ID, 11L, LocalDateTime.of(2026, Month.AUGUST, 2, 10, 30));
        UserBootcamp secondBootcamp = new UserBootcamp(null, USER_ID, 12L, LocalDateTime.of(2026, Month.AUGUST, 2, 10, 35));
        UserBootcampEntity firstEntity = new UserBootcampEntity(101L, USER_ID, 11L, firstBootcamp.createdAt());
        UserBootcampEntity secondEntity = new UserBootcampEntity(102L, USER_ID, 12L, secondBootcamp.createdAt());

        when(userBootcampMapper.toEntity(firstBootcamp)).thenReturn(firstEntity);
        when(userBootcampMapper.toEntity(secondBootcamp)).thenReturn(secondEntity);
        when(userBootcampRepository.saveAll(List.of(firstEntity, secondEntity))).thenReturn(Flux.just(firstEntity, secondEntity));
        when(userBootcampMapper.toModel(firstEntity)).thenReturn(firstBootcamp);
        when(userBootcampMapper.toModel(secondEntity)).thenReturn(secondBootcamp);

        ArgumentCaptor<List<UserBootcampEntity>> entityCaptor = ArgumentCaptor.forClass(List.class);

        // When
        Flux<UserBootcamp> result = userBootcampPersistenceAdapter.saveAll(List.of(firstBootcamp, secondBootcamp));

        // Then
        StepVerifier.create(result)
                .expectNext(firstBootcamp)
                .expectNext(secondBootcamp)
                .verifyComplete();

        verify(userBootcampMapper, times(1)).toEntity(firstBootcamp);
        verify(userBootcampMapper, times(1)).toEntity(secondBootcamp);
        verify(userBootcampRepository, times(1)).saveAll(entityCaptor.capture());
        verify(userBootcampMapper, times(1)).toModel(firstEntity);
        verify(userBootcampMapper, times(1)).toModel(secondEntity);

        List<UserBootcampEntity> capturedEntities = entityCaptor.getValue();
        assertEquals(2, capturedEntities.size());
        assertEquals(firstEntity, capturedEntities.get(0));
        assertEquals(secondEntity, capturedEntities.get(1));
        assertNotNull(capturedEntities.get(0).getCreatedAt());
        assertNotNull(capturedEntities.get(1).getCreatedAt());
        verifyNoMoreInteractions(userBootcampRepository, userBootcampMapper);
    }
}