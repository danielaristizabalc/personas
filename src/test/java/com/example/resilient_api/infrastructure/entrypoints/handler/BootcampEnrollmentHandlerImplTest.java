package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.usecase.BootcampEnrollmentUseCase;
import com.example.resilient_api.infrastructure.entrypoints.dto.BootcampEnrollmentRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;

@ExtendWith(MockitoExtension.class)
class BootcampEnrollmentHandlerImplTest {

    private static final String ROUTE = "/users/%s/bootcamps";
    private static final String MESSAGE_ID_HEADER = "x-message-id";
    private static final String MESSAGE_ID = "msg-456";
    private static final String USER_ID = "10";
    private static final Long USER_ID_AS_LONG = 10L;
    private static final List<Long> BOOTCAMP_IDS = List.of(1L, 2L, 3L);
    private static final String JSON_CODE = "$.code";
    private static final String JSON_MESSAGE = "$.message";
    private static final String JSON_IDENTIFIER = "$.identifier";
    private static final String JSON_ERROR_CODE = "$.errors[0].code";
    private static final String JSON_ERROR_MESSAGE = "$.errors[0].message";
    private static final String JSON_ERROR_PARAM = "$.errors[0].param";

    @Mock
    private BootcampEnrollmentUseCase bootcampEnrollmentUseCase;

    @InjectMocks
    private BootcampEnrollmentHandlerImpl bootcampEnrollmentHandler;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        RouterFunction<ServerResponse> routerFunction = RouterFunctions.route(
                POST(ROUTE.formatted("{userId}")),
                bootcampEnrollmentHandler::enrollUserInBootcamps
        );

        webTestClient = WebTestClient.bindToRouterFunction(routerFunction).build();
    }

    @Test
    void debeInscribirBootcampsCuandoLaSolicitudEsValida() {
        // Given
        BootcampEnrollmentRequest request = new BootcampEnrollmentRequest(BOOTCAMP_IDS);
        when(bootcampEnrollmentUseCase.enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID)).thenReturn(Mono.empty());

        // When
        webTestClient.post()
                .uri(ROUTE.formatted(USER_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class).isEqualTo(TechnicalMessage.BOOTCAMPS_ENROLLED.getMessage());

        // Then
        verify(bootcampEnrollmentUseCase, times(1)).enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID);
    }

    @Test
    void debeRetornarBadRequestCuandoElUserIdEsInvalido() {
        // Given
        BootcampEnrollmentRequest request = new BootcampEnrollmentRequest(BOOTCAMP_IDS);

        // When
        webTestClient.post()
                .uri(ROUTE.formatted("abc"))
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath(JSON_CODE).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getCode())
                .jsonPath(JSON_MESSAGE).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getMessage())
                .jsonPath(JSON_IDENTIFIER).isEqualTo(MESSAGE_ID)
                .jsonPath(JSON_ERROR_CODE).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getCode())
                .jsonPath(JSON_ERROR_MESSAGE).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getMessage())
                .jsonPath(JSON_ERROR_PARAM).doesNotExist();

        // Then
        verify(bootcampEnrollmentUseCase, times(0)).enrollBootcamps(eq(USER_ID_AS_LONG), anyList(), eq(MESSAGE_ID));
    }

    @Test
    void debeRetornarBadRequestCuandoOcurreBusinessException() {
        // Given
        BootcampEnrollmentRequest request = new BootcampEnrollmentRequest(BOOTCAMP_IDS);
        when(bootcampEnrollmentUseCase.enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID))
                .thenReturn(Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_NOT_FOUND)));

        // When
        webTestClient.post()
                .uri(ROUTE.formatted(USER_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath(JSON_CODE).isEqualTo(TechnicalMessage.BOOTCAMP_NOT_FOUND.getCode())
                .jsonPath(JSON_MESSAGE).isEqualTo(TechnicalMessage.BOOTCAMP_NOT_FOUND.getMessage())
                .jsonPath(JSON_IDENTIFIER).isEqualTo(MESSAGE_ID)
                .jsonPath(JSON_ERROR_CODE).isEqualTo(TechnicalMessage.BOOTCAMP_NOT_FOUND.getCode())
                .jsonPath(JSON_ERROR_MESSAGE).isEqualTo(TechnicalMessage.BOOTCAMP_NOT_FOUND.getMessage());

        // Then
        verify(bootcampEnrollmentUseCase, times(1)).enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID);
    }

    @Test
    void debeRetornarInternalServerErrorCuandoOcurreTechnicalException() {
        // Given
        BootcampEnrollmentRequest request = new BootcampEnrollmentRequest(BOOTCAMP_IDS);
        when(bootcampEnrollmentUseCase.enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID))
                .thenReturn(Mono.error(new TechnicalException(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS)));

        // When
        webTestClient.post()
                .uri(ROUTE.formatted(USER_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(request)
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath(JSON_CODE).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getCode())
                .jsonPath(JSON_MESSAGE).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getMessage())
                .jsonPath(JSON_IDENTIFIER).isEqualTo(MESSAGE_ID)
                .jsonPath(JSON_ERROR_CODE).isEqualTo(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS.getCode())
                .jsonPath(JSON_ERROR_MESSAGE).isEqualTo(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS.getMessage())
                .jsonPath(JSON_ERROR_PARAM).doesNotExist();

        // Then
        verify(bootcampEnrollmentUseCase, times(1)).enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID);
    }

    @Test
    void debeRetornarInternalServerErrorCuandoOcurreUnaExcepcionNoControlada() {
        // Given
        BootcampEnrollmentRequest request = new BootcampEnrollmentRequest(BOOTCAMP_IDS);
        when(bootcampEnrollmentUseCase.enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID))
                .thenReturn(Mono.error(new IllegalStateException("boom")));

        // When
        webTestClient.post()
                .uri(ROUTE.formatted(USER_ID))
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(request)
                .exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath(JSON_CODE).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getCode())
                .jsonPath(JSON_MESSAGE).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getMessage())
                .jsonPath(JSON_IDENTIFIER).isEqualTo(MESSAGE_ID)
                .jsonPath(JSON_ERROR_CODE).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getCode())
                .jsonPath(JSON_ERROR_MESSAGE).isEqualTo(TechnicalMessage.INTERNAL_ERROR.getMessage())
                .jsonPath(JSON_ERROR_PARAM).doesNotExist();

        // Then
        verify(bootcampEnrollmentUseCase, times(1)).enrollBootcamps(USER_ID_AS_LONG, BOOTCAMP_IDS, MESSAGE_ID);
    }
}