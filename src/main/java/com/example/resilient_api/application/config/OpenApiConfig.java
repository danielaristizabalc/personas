package com.example.resilient_api.application.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Usuarios API",
                version = "v1",
                description = "Documentación OpenAPI de los endpoints funcionales de usuarios e inscripción a bootcamps"
        )
)
public class OpenApiConfig {
}