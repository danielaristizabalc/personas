package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.User;
import com.example.resilient_api.domain.api.UserServicePort;
import com.example.resilient_api.infrastructure.entrypoints.dto.UserDTO;
import com.example.resilient_api.infrastructure.entrypoints.mapper.UserMapper;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;

@ExtendWith(MockitoExtension.class)
class UserHandlerImplTest {

    private static final String USER_PATH = "/user";
    private static final String MESSAGE_ID_HEADER = "x-message-id";
    private static final String MESSAGE_ID = "msg-123";
    private static final String USER_NAME = "Juan Perez";
    private static final String USER_EMAIL = "juan@example.com";
    private static final String JSON_CODE = "$.code";
    private static final String JSON_MESSAGE = "$.message";
    private static final String JSON_IDENTIFIER = "$.identifier";
    private static final String JSON_ERROR_CODE = "$.errors[0].code";
    private static final String JSON_ERROR_MESSAGE = "$.errors[0].message";
    private static final String JSON_ERROR_PARAM = "$.errors[0].param";

    @Mock
    private UserServicePort userServicePort;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserHandlerImpl userHandler;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        RouterFunction<ServerResponse> routerFunction = RouterFunctions.route(POST(USER_PATH), userHandler::createUser);
        webTestClient = WebTestClient.bindToRouterFunction(routerFunction).build();
    }

    @Test
    void debeCrearUsuarioCuandoLaSolicitudEsValida() {
        // Given
        UserDTO userDTO = new UserDTO(null, USER_NAME, USER_EMAIL);
        User user = new User(1L, USER_NAME, USER_EMAIL);

        when(userMapper.userDTOToUser(userDTO)).thenReturn(user);
        when(userServicePort.registerUser(user, MESSAGE_ID)).thenReturn(Mono.just(user));

        // When
        webTestClient.post()
                .uri(USER_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(userDTO)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class).isEqualTo(TechnicalMessage.USER_CREATED.getMessage());

        // Then
        verify(userMapper, times(1)).userDTOToUser(userDTO);
        verify(userServicePort, times(1)).registerUser(user, MESSAGE_ID);
    }

    @Test
    void debeRetornarBadRequestCuandoOcurreBusinessException() {
        // Given
        UserDTO userDTO = new UserDTO(null, USER_NAME, USER_EMAIL);
        User user = new User(1L, USER_NAME, USER_EMAIL);

        when(userMapper.userDTOToUser(userDTO)).thenReturn(user);
        when(userServicePort.registerUser(user, MESSAGE_ID)).thenReturn(Mono.error(new BusinessException(TechnicalMessage.USER_ALREADY_EXISTS)));

        // When
        webTestClient.post()
                .uri(USER_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(userDTO)
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath(JSON_CODE).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getCode())
                .jsonPath(JSON_MESSAGE).isEqualTo(TechnicalMessage.INVALID_PARAMETERS.getMessage())
                .jsonPath(JSON_IDENTIFIER).isEqualTo(MESSAGE_ID)
                .jsonPath(JSON_ERROR_CODE).isEqualTo(TechnicalMessage.USER_ALREADY_EXISTS.getCode())
                .jsonPath(JSON_ERROR_MESSAGE).isEqualTo(TechnicalMessage.USER_ALREADY_EXISTS.getMessage())
                .jsonPath(JSON_ERROR_PARAM).doesNotExist();

        // Then
        verify(userMapper, times(1)).userDTOToUser(userDTO);
        verify(userServicePort, times(1)).registerUser(user, MESSAGE_ID);
    }

    @Test
    void debeRetornarInternalServerErrorCuandoOcurreTechnicalException() {
        // Given
        UserDTO userDTO = new UserDTO(null, USER_NAME, USER_EMAIL);
        User user = new User(1L, USER_NAME, USER_EMAIL);

        when(userMapper.userDTOToUser(userDTO)).thenReturn(user);
        when(userServicePort.registerUser(user, MESSAGE_ID)).thenReturn(Mono.error(new TechnicalException(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS)));

        // When
        webTestClient.post()
                .uri(USER_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(userDTO)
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
        verify(userMapper, times(1)).userDTOToUser(userDTO);
        verify(userServicePort, times(1)).registerUser(user, MESSAGE_ID);
    }

    @Test
    void debeRetornarInternalServerErrorCuandoOcurreUnaExcepcionNoControlada() {
        // Given
        UserDTO userDTO = new UserDTO(null, USER_NAME, USER_EMAIL);
        User user = new User(1L, USER_NAME, USER_EMAIL);

        when(userMapper.userDTOToUser(userDTO)).thenReturn(user);
        when(userServicePort.registerUser(user, MESSAGE_ID)).thenReturn(Mono.error(new IllegalStateException("boom")));

        // When
        webTestClient.post()
                .uri(USER_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header(MESSAGE_ID_HEADER, MESSAGE_ID)
                .bodyValue(userDTO)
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
        verify(userMapper, times(1)).userDTOToUser(userDTO);
        verify(userServicePort, times(1)).registerUser(user, MESSAGE_ID);
    }
}