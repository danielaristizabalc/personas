package com.example.resilient_api.infrastructure.adapters.reportregistrationadapter.dto;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties("report-registration")
public class ReportRegistrationProperties {
    private String baseUrl;
}