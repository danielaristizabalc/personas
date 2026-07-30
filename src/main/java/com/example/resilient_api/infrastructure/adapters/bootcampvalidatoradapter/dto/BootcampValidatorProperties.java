package com.example.resilient_api.infrastructure.adapters.bootcampvalidatoradapter.dto;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties("bootcamp-validator")
public class BootcampValidatorProperties {
    private String baseUrl;
}