package com.example.resilient_api.infrastructure.adapters.reportregistrationadapter;

import com.example.resilient_api.domain.spi.ReportRegistrationGateway;
import com.example.resilient_api.infrastructure.adapters.reportregistrationadapter.dto.ReportRegistrationProperties;
import com.example.resilient_api.infrastructure.adapters.reportregistrationadapter.dto.ReportRegistrationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class ReportRegistrationAdapter implements ReportRegistrationGateway {

    private final WebClient webClient;

    public ReportRegistrationAdapter(ReportRegistrationProperties properties) {
        this.webClient = WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public Mono<Void> sendRegistrationReport(Long bootcampId, String nombre, String correo) {
        return webClient.post()
                .uri("/report/registration")
                .bodyValue(new ReportRegistrationRequest(bootcampId, nombre, correo))
                .retrieve()
                .bodyToMono(Void.class)
                .doOnSuccess(ignored -> log.info("Reporte de inscripción enviado para bootcampId {}", bootcampId));
    }
}