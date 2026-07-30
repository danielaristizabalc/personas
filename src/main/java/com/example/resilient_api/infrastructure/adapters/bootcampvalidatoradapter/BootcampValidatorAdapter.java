package com.example.resilient_api.infrastructure.adapters.bootcampvalidatoradapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.BootcampValidationItem;
import com.example.resilient_api.domain.spi.BootcampValidatorGateway;
import com.example.resilient_api.infrastructure.adapters.bootcampvalidatoradapter.dto.BootcampValidationResponse;
import com.example.resilient_api.infrastructure.adapters.bootcampvalidatoradapter.dto.BootcampValidatorProperties;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.retry.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class BootcampValidatorAdapter implements BootcampValidatorGateway {

    private final WebClient webClient;
    private final Retry retry;
    private final Bulkhead bulkhead;

    public BootcampValidatorAdapter(BootcampValidatorProperties bootcampValidatorProperties,
                                    Retry retry,
                                    Bulkhead bulkhead) {
        this.retry = retry;
        this.bulkhead = bulkhead;
        this.webClient = WebClient.builder()
                .baseUrl(bootcampValidatorProperties.getBaseUrl())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    @CircuitBreaker(name = "bootcampValidator", fallbackMethod = "fallback")
    public Mono<List<BootcampValidationItem>> validateBootcamps(List<Long> bootcampIds, String messageId) {
        log.info("Starting bootcamp validation for bootcampIds: {} with messageId: {}", bootcampIds, messageId);
        return webClient.post()
                .uri("/bootcamp/validate")
                .bodyValue(Map.of("idBootcamps", bootcampIds))
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response -> buildErrorResponse(response, TechnicalMessage.ADAPTER_RESPONSE_NOT_FOUND))
                .onStatus(HttpStatusCode::is5xxServerError, response -> buildErrorResponse(response, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS))
                .bodyToMono(BootcampValidationResponse.class)
                .map(BootcampValidationResponse::data)
                .map(BootcampValidationResponse.Data::bootcamps)
                .doOnNext(response -> log.info("Received bootcamp validation response for messageId: {}: {}", messageId, response))
                .transformDeferred(RetryOperator.of(retry))
                .transformDeferred(mono -> Mono.defer(() -> bulkhead.executeSupplier(() -> mono)))
                .doOnTerminate(() -> log.info("Completed bootcamp validation process for messageId: {}", messageId))
                .doOnError(e -> log.error("Error occurred in bootcamp validation for messageId: {}", messageId, e));
    }

    public Mono<List<BootcampValidationItem>> fallback(Throwable t) {
        log.error("Bootcamp validation fallback activated", t);
        return Mono.error(t);
    }

    private Mono<Throwable> buildErrorResponse(ClientResponse response, TechnicalMessage technicalMessage) {
        return response.bodyToMono(String.class)
                .defaultIfEmpty(technicalMessage.getMessage())
                .flatMap(errorBody -> {
                    log.error("Bootcamp validation error body: {}", errorBody);
                    return Mono.error(
                            response.statusCode().is5xxServerError() ?
                                    new TechnicalException(technicalMessage) :
                                    new BusinessException(technicalMessage));
                });
    }
}