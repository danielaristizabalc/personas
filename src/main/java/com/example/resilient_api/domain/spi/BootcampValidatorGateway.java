package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.BootcampValidationItem;
import reactor.core.publisher.Mono;

import java.util.List;

public interface BootcampValidatorGateway {

    Mono<List<BootcampValidationItem>> validateBootcamps(List<Long> bootcampIds, String messageId);
}