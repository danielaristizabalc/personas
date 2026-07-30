package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.usecase.BootcampEnrollmentUseCase;
import com.example.resilient_api.infrastructure.entrypoints.dto.BootcampEnrollmentRequest;
import com.example.resilient_api.infrastructure.entrypoints.util.APIResponse;
import com.example.resilient_api.infrastructure.entrypoints.util.ErrorDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.time.Instant;
import java.util.List;

import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;
import static com.example.resilient_api.infrastructure.entrypoints.util.Constants.USER_ERROR;

@Component
@RequiredArgsConstructor
@Slf4j
public class BootcampEnrollmentHandlerImpl {

    private final BootcampEnrollmentUseCase bootcampEnrollmentUseCase;

    public Mono<ServerResponse> enrollUserInBootcamps(ServerRequest request) {
        String messageId = getMessageId(request);
        Long userId;

        try {
            userId = Long.valueOf(request.pathVariable("userId"));
        } catch (Exception ex) {
            return buildErrorResponse(HttpStatus.BAD_REQUEST,
                    messageId,
                    TechnicalMessage.INVALID_PARAMETERS,
                    List.of(ErrorDTO.builder()
                            .code(TechnicalMessage.INVALID_PARAMETERS.getCode())
                            .message(TechnicalMessage.INVALID_PARAMETERS.getMessage())
                            .param(TechnicalMessage.INVALID_PARAMETERS.getParam())
                            .build()));
        }

        return request.bodyToMono(BootcampEnrollmentRequest.class)
                .flatMap(body -> bootcampEnrollmentUseCase.enrollBootcamps(userId, body.idBootcamps(), messageId)
                        .doOnSuccess(unused -> log.info("Bootcamps enrolled successfully for userId: {} with messageId: {}", userId, messageId))
                )
                .flatMap(unused -> ServerResponse
                        .status(HttpStatus.CREATED)
                        .bodyValue(TechnicalMessage.BOOTCAMPS_ENROLLED.getMessage()))
                .contextWrite(buildContext(messageId))
                .doOnError(ex -> log.error(USER_ERROR, ex))
                .onErrorResume(BusinessException.class, ex -> buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        messageId,
                        ex.getTechnicalMessage(),
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(TechnicalException.class, ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        messageId,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .message(ex.getTechnicalMessage().getMessage())
                                .param(ex.getTechnicalMessage().getParam())
                                .build())))
                .onErrorResume(ex -> {
                    log.error("Unexpected error occurred for userId: {} and messageId: {}", userId, messageId, ex);
                    return buildErrorResponse(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            messageId,
                            TechnicalMessage.INTERNAL_ERROR,
                            List.of(ErrorDTO.builder()
                                    .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                    .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                    .build()));
                });
    }

    private Mono<ServerResponse> buildErrorResponse(HttpStatus httpStatus, String identifier, TechnicalMessage error,
                                                    List<ErrorDTO> errors) {
        return Mono.defer(() -> {
            APIResponse apiErrorResponse = APIResponse
                    .builder()
                    .code(error.getCode())
                    .message(error.getMessage())
                    .identifier(identifier)
                    .date(Instant.now().toString())
                    .errors(errors)
                    .build();
            return ServerResponse.status(httpStatus)
                    .bodyValue(apiErrorResponse);
        });
    }

    private String getMessageId(ServerRequest serverRequest) {
        return serverRequest.headers().firstHeader(X_MESSAGE_ID);
    }

        private Context buildContext(String messageId) {
                return messageId == null ? Context.empty() : Context.of(X_MESSAGE_ID, messageId);
        }
}