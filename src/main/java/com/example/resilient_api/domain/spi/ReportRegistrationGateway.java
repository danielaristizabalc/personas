package com.example.resilient_api.domain.spi;

import reactor.core.publisher.Mono;

public interface ReportRegistrationGateway {

    Mono<Void> sendRegistrationReport(Long bootcampId, String nombre, String correo);
}