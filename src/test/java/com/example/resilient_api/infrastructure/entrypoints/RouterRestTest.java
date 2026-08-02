package com.example.resilient_api.infrastructure.entrypoints;

import com.example.resilient_api.infrastructure.entrypoints.handler.BootcampEnrollmentHandlerImpl;
import com.example.resilient_api.infrastructure.entrypoints.handler.UserHandlerImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;

import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouterRestTest {

    @Mock
    private UserHandlerImpl userHandler;

    @Mock
    private BootcampEnrollmentHandlerImpl bootcampEnrollmentHandler;

    @InjectMocks
    private RouterRest routerRest;

    private WebTestClient userRouterClient;
    private WebTestClient bootcampRouterClient;

    @BeforeEach
    void setUp() {
        RouterFunction<ServerResponse> userRouterFunction = routerRest.routerFunction(userHandler);
        RouterFunction<ServerResponse> bootcampRouterFunction = routerRest.bootcampRouterFunction(bootcampEnrollmentHandler);

        userRouterClient = WebTestClient.bindToRouterFunction(userRouterFunction).build();
        bootcampRouterClient = WebTestClient.bindToRouterFunction(bootcampRouterFunction).build();
    }

    @Test
    void debeEnrutarPostUserYDelegarEnUserHandler() {
        // Given
        when(userHandler.createUser(any(ServerRequest.class)))
            .thenReturn(ServerResponse.status(HttpStatus.CREATED).bodyValue("Usuario creado exitosamente"));

        // When
        userRouterClient.post()
                .uri("/user")
            .exchange()
            .expectStatus().isCreated()
            .expectBody(String.class).isEqualTo("Usuario creado exitosamente");

        // Then
        verify(userHandler, times(1)).createUser(any(ServerRequest.class));
    }

    @Test
    void debeEnrutarPostUserIdBootcampsYDelegarEnBootcampHandler() {
        // Given
        when(bootcampEnrollmentHandler.enrollUserInBootcamps(any(ServerRequest.class)))
            .thenReturn(ServerResponse.status(HttpStatus.CREATED).bodyValue("Inscripción a bootcamps realizada exitosamente"));

        // When
        bootcampRouterClient.post()
                .uri("/users/10/bootcamps")
            .exchange()
            .expectStatus().isCreated()
            .expectBody(String.class).isEqualTo("Inscripción a bootcamps realizada exitosamente");

        // Then
        verify(bootcampEnrollmentHandler, times(1)).enrollUserInBootcamps(any(ServerRequest.class));
    }
}
