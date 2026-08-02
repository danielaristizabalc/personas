package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.BootcampValidationItem;
import com.example.resilient_api.domain.model.User;
import com.example.resilient_api.domain.model.UserBootcamp;
import com.example.resilient_api.domain.spi.BootcampValidatorGateway;
import com.example.resilient_api.domain.spi.ReportRegistrationGateway;
import com.example.resilient_api.domain.spi.UserBootcampPersistencePort;
import com.example.resilient_api.domain.spi.UserPersistencePort;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampEnrollmentUseCaseTest {

    private static final Long USER_ID = 10L;
    private static final String MESSAGE_ID = "msg-456";
    private static final String USER_NAME = "Juan Perez";
    private static final String USER_EMAIL = "juan@example.com";
    private static final List<Long> REQUESTED_BOOTCAMP_IDS = List.of(1L, 2L);
    private static final List<Long> TOO_MANY_BOOTCAMP_IDS = List.of(1L, 2L, 3L, 4L, 5L, 6L);

    @Mock
    private UserPersistencePort userPersistencePort;

    @Mock
    private UserBootcampPersistencePort userBootcampPersistencePort;

    @Mock
    private BootcampValidatorGateway bootcampValidatorGateway;

    @Mock
    private ReportRegistrationGateway reportRegistrationGateway;

    @InjectMocks
    private BootcampEnrollmentUseCase bootcampEnrollmentUseCase;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User(USER_ID, USER_NAME, USER_EMAIL);
    }

    @Test
    void debeInscribirBootcampsCuandoLaSolicitudEsValida() {
        // Given
        List<BootcampValidationItem> requestedBootcamps = List.of(
                bootcamp(1L, LocalDate.of(2026, Month.JANUARY, 10), 3),
                bootcamp(2L, LocalDate.of(2026, Month.FEBRUARY, 15), 2)
        );

        when(userPersistencePort.existsById(USER_ID)).thenReturn(Mono.just(true));
        when(bootcampValidatorGateway.validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID)).thenReturn(Mono.just(requestedBootcamps));
        when(userBootcampPersistencePort.countByUserId(USER_ID)).thenReturn(Mono.just(1L));
        when(userBootcampPersistencePort.findByUserId(USER_ID)).thenReturn(Flux.empty());
        when(userBootcampPersistencePort.saveAll(anyList())).thenAnswer(invocation -> Flux.fromIterable(invocation.getArgument(0)));
        when(userPersistencePort.findById(USER_ID)).thenReturn(Mono.just(user));
        when(reportRegistrationGateway.sendRegistrationReport(anyLong(), eq(USER_NAME), eq(USER_EMAIL))).thenReturn(Mono.empty());

        ArgumentCaptor<List<UserBootcamp>> savedEnrollmentsCaptor = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<Long> bootcampIdCaptor = ArgumentCaptor.forClass(Long.class);

        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .verifyComplete();

        verify(userPersistencePort, times(1)).existsById(USER_ID);
        verify(bootcampValidatorGateway, times(1)).validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);
        verify(userBootcampPersistencePort, times(1)).countByUserId(USER_ID);
        verify(userBootcampPersistencePort, times(1)).findByUserId(USER_ID);
        verify(userBootcampPersistencePort, times(1)).saveAll(savedEnrollmentsCaptor.capture());

        List<UserBootcamp> capturedEnrollments = savedEnrollmentsCaptor.getValue();
        assertEquals(2, capturedEnrollments.size());
        assertEquals(USER_ID, capturedEnrollments.get(0).userId());
        assertEquals(1L, capturedEnrollments.get(0).bootcampId());
        assertEquals(USER_ID, capturedEnrollments.get(1).userId());
        assertEquals(2L, capturedEnrollments.get(1).bootcampId());
        assertNotNull(capturedEnrollments.get(0).createdAt());
        assertNotNull(capturedEnrollments.get(1).createdAt());

        verify(userPersistencePort, timeout(1000).times(1)).findById(USER_ID);
        verify(reportRegistrationGateway, timeout(1000).times(2)).sendRegistrationReport(bootcampIdCaptor.capture(), eq(USER_NAME), eq(USER_EMAIL));
        List<Long> reportedBootcampIds = bootcampIdCaptor.getAllValues();
        assertEquals(2, reportedBootcampIds.size());
        assertTrue(reportedBootcampIds.containsAll(REQUESTED_BOOTCAMP_IDS));
        assertFalse(reportedBootcampIds.contains(3L));
    }

    @Test
    void debeRetornarBusinessExceptionCuandoLaSolicitudDeBootcampsEstaVacia() {
        // Given
        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, List.of(), MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> assertBusinessException(error, TechnicalMessage.INVALID_BOOTCAMP_REQUEST))
                .verify();

        verifyNoInteractions(userPersistencePort, userBootcampPersistencePort, bootcampValidatorGateway, reportRegistrationGateway);
    }

    @Test
    void debeRetornarBusinessExceptionCuandoSeSuperaElMaximoDeBootcampsSolicitados() {
        // Given
        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, TOO_MANY_BOOTCAMP_IDS, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> assertBusinessException(error, TechnicalMessage.MAX_BOOTCAMPS_EXCEEDED))
                .verify();

        verifyNoInteractions(userPersistencePort, userBootcampPersistencePort, bootcampValidatorGateway, reportRegistrationGateway);
    }

    @Test
    void debeRetornarBusinessExceptionCuandoElUsuarioNoExiste() {
        // Given
        when(userPersistencePort.existsById(USER_ID)).thenReturn(Mono.just(false));

        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> assertBusinessException(error, TechnicalMessage.USER_NOT_FOUND))
                .verify();

        verify(userPersistencePort, times(1)).existsById(USER_ID);
        verifyNoMoreInteractions(userPersistencePort);
        verifyNoInteractions(userBootcampPersistencePort, bootcampValidatorGateway, reportRegistrationGateway);
    }

    @Test
    void debeRetornarBusinessExceptionCuandoUnoDeLosBootcampsNoExiste() {
        // Given
        List<BootcampValidationItem> missingBootcampResponse = List.of(
                bootcamp(1L, LocalDate.of(2026, Month.JANUARY, 10), 3)
        );

        when(userPersistencePort.existsById(USER_ID)).thenReturn(Mono.just(true));
        when(bootcampValidatorGateway.validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID)).thenReturn(Mono.just(missingBootcampResponse));

        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> assertBusinessException(error, TechnicalMessage.BOOTCAMP_NOT_FOUND))
                .verify();

        verify(userPersistencePort, times(1)).existsById(USER_ID);
        verify(bootcampValidatorGateway, times(1)).validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);
        verifyNoInteractions(userBootcampPersistencePort, reportRegistrationGateway);
    }

    @Test
    void debeRetornarBusinessExceptionCuandoLaInformacionDelBootcampEsInvalida() {
        // Given
        List<BootcampValidationItem> invalidBootcampResponse = List.of(
                bootcamp(1L, null, 3),
                bootcamp(2L, LocalDate.of(2026, Month.FEBRUARY, 15), 2)
        );

        when(userPersistencePort.existsById(USER_ID)).thenReturn(Mono.just(true));
        when(bootcampValidatorGateway.validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID)).thenReturn(Mono.just(invalidBootcampResponse));

        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> assertBusinessException(error, TechnicalMessage.INVALID_BOOTCAMP_REQUEST))
                .verify();

        verify(userPersistencePort, times(1)).existsById(USER_ID);
        verify(bootcampValidatorGateway, times(1)).validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);
        verifyNoInteractions(userBootcampPersistencePort, reportRegistrationGateway);
    }

    @Test
    void debeRetornarBusinessExceptionCuandoLaCapacidadActualSeSuperaConLaNuevaInscripcion() {
        // Given
        List<BootcampValidationItem> requestedBootcamps = List.of(
                bootcamp(1L, LocalDate.of(2026, Month.JANUARY, 10), 3),
                bootcamp(2L, LocalDate.of(2026, Month.FEBRUARY, 15), 2)
        );

        when(userPersistencePort.existsById(USER_ID)).thenReturn(Mono.just(true));
        when(bootcampValidatorGateway.validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID)).thenReturn(Mono.just(requestedBootcamps));
        when(userBootcampPersistencePort.countByUserId(USER_ID)).thenReturn(Mono.just(4L));

        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> assertBusinessException(error, TechnicalMessage.MAX_BOOTCAMPS_EXCEEDED))
                .verify();

        verify(userPersistencePort, times(1)).existsById(USER_ID);
        verify(bootcampValidatorGateway, times(1)).validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);
        verify(userBootcampPersistencePort, times(1)).countByUserId(USER_ID);
        verifyNoMoreInteractions(userBootcampPersistencePort);
        verifyNoInteractions(reportRegistrationGateway);
    }

    @Test
    void debeRetornarBusinessExceptionCuandoHayTraslapeConUnaInscripcionExistente() {
        // Given
        List<BootcampValidationItem> requestedBootcamps = List.of(
                bootcamp(1L, LocalDate.of(2026, Month.JANUARY, 10), 5),
                bootcamp(2L, LocalDate.of(2026, Month.FEBRUARY, 15), 2)
        );
        List<BootcampValidationItem> existingBootcamps = List.of(
                bootcamp(10L, LocalDate.of(2026, Month.JANUARY, 12), 3)
        );

        when(userPersistencePort.existsById(USER_ID)).thenReturn(Mono.just(true));
        when(bootcampValidatorGateway.validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID)).thenReturn(Mono.just(requestedBootcamps));
        when(userBootcampPersistencePort.countByUserId(USER_ID)).thenReturn(Mono.just(1L));
        when(userBootcampPersistencePort.findByUserId(USER_ID)).thenReturn(Flux.just(new UserBootcamp(50L, USER_ID, 10L, LocalDateTime.now(ZoneOffset.UTC))));
        when(bootcampValidatorGateway.validateBootcamps(List.of(10L), MESSAGE_ID)).thenReturn(Mono.just(existingBootcamps));

        // When
        Mono<Void> result = bootcampEnrollmentUseCase.enrollBootcamps(USER_ID, REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);

        // Then
        StepVerifier.create(result)
                .expectErrorSatisfies(error -> assertBusinessException(error, TechnicalMessage.BOOTCAMP_OVERLAP))
                .verify();

        verify(userPersistencePort, times(1)).existsById(USER_ID);
        verify(bootcampValidatorGateway, times(1)).validateBootcamps(REQUESTED_BOOTCAMP_IDS, MESSAGE_ID);
        verify(bootcampValidatorGateway, times(1)).validateBootcamps(List.of(10L), MESSAGE_ID);
        verify(userBootcampPersistencePort, times(1)).countByUserId(USER_ID);
        verify(userBootcampPersistencePort, times(1)).findByUserId(USER_ID);
        verifyNoInteractions(reportRegistrationGateway);
    }

    private BootcampValidationItem bootcamp(Long id, LocalDate releaseDate, Integer duration) {
        return new BootcampValidationItem(id, "Bootcamp " + id, releaseDate, duration);
    }

    private void assertBusinessException(Throwable error, TechnicalMessage expectedTechnicalMessage) {
        assertTrue(error instanceof BusinessException);
        BusinessException businessException = (BusinessException) error;
        assertEquals(expectedTechnicalMessage, businessException.getTechnicalMessage());
        assertEquals(expectedTechnicalMessage.getMessage(), businessException.getMessage());
    }
}