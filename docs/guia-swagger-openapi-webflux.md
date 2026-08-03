# Guía reutilizable de Swagger/OpenAPI para microservicios WebFlux

Esta guía resume la forma recomendada de documentar APIs con springdoc-openapi en microservicios Spring WebFlux funcionales. La idea es que puedas copiarla a otro servicio y ajustar solo nombres, rutas y modelos.

## 1. Dependencia base

Usa el starter de springdoc para WebFlux con Swagger UI:

```gradle
implementation 'org.springdoc:springdoc-openapi-starter-webflux-ui:3.1.0'
```

Si el microservicio no necesita Swagger UI, puedes usar solo el starter de API para WebFlux.

## 2. Configuración mínima

Define un bean de OpenAPI con información general de la API:

```java
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Nombre del microservicio",
                version = "v1",
                description = "Descripción corta de la API"
        )
)
public class OpenApiConfig {
}
```

## 3. Ubicación de la documentación

Con la configuración estándar, los puntos de acceso son:

- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`

Si necesitas otro path, ajústalo en `application.yml` o `application.properties`.

## 4. Documentar routers funcionales

Para WebFlux funcional, documenta cada bean de router con `@RouterOperation`.

Reglas recomendadas:

- Un `@RouterOperation` por ruta.
- Completar siempre `operationId`.
- Indicar `path` cuando el router tenga más de una ruta.
- Referenciar el handler con `beanClass` y `beanMethod` cuando aplique.
- Declarar `summary`, `description`, `tags`, `parameters`, `requestBody` y `responses`.

Ejemplo:

```java
@Bean
@RouterOperation(
        path = "/users/{userId}/bootcamps",
        beanClass = BootcampEnrollmentHandlerImpl.class,
        beanMethod = "enrollUserInBootcamps",
        operation = @Operation(
                operationId = "enrollUserInBootcamps",
                summary = "Inscribir usuario en bootcamps",
                description = "Asocia uno o varios bootcamps a un usuario existente.",
                tags = {"Bootcamp Enrollment"},
                parameters = {
                        @Parameter(
                                name = "userId",
                                in = ParameterIn.PATH,
                                required = true,
                                description = "Identificador del usuario"
                        )
                }
        )
)
public RouterFunction<ServerResponse> bootcampRouterFunction(BootcampEnrollmentHandlerImpl handler) {
    return route(POST("/users/{userId}/bootcamps"), handler::enrollUserInBootcamps);
}
```

## 5. Documentar modelos de entrada y salida

En DTOs y records, agrega `@Schema` en campos importantes para que Swagger muestre nombres, descripciones y ejemplos claros.

Recomendación:

- Documentar los campos requeridos.
- Marcar campos opcionales con una descripción clara.
- Usar `@JsonInclude` si hay campos que no deben serializarse vacíos.

## 6. Documentar respuestas de error

Para respuestas de error, reutiliza un DTO común como `APIResponse` y documenta al menos:

- Código HTTP
- Mensaje técnico o funcional
- Identificador de la petición, si existe
- Lista de errores de validación

## 7. Convenciones recomendadas para otro microservicio

Cuando copies esta configuración a otro servicio:

- Cambia `title`, `description` y `version` en `OpenApiConfig`.
- Ajusta los `tags` al dominio del nuevo microservicio.
- Mantén un `operationId` único por ruta.
- Documenta los path variables y request bodies explícitamente.
- Si el microservicio expone más de un router funcional, documenta cada ruta por separado.
- Si usas headers obligatorios como `x-message-id`, decláralos como `@Parameter(in = ParameterIn.HEADER, ...)`.

## 8. Ejemplo de checklist antes de cerrar la documentación

- La dependencia springdoc está incluida.
- Swagger UI abre sin error.
- `/v3/api-docs` devuelve la especificación.
- Todos los routers funcionales tienen `@RouterOperation`.
- Los DTOs principales tienen descripciones útiles.
- Los códigos de respuesta importantes están documentados.
- El nombre de la API coincide con el microservicio.

## 9. Sugerencia para reutilización

Si el siguiente microservicio comparte el mismo estilo, copia estos tres puntos como base:

1. Dependencia springdoc para WebFlux.
2. `OpenApiConfig` con `@OpenAPIDefinition`.
3. `@RouterOperation` en cada ruta funcional.

Con eso tendrás una documentación consistente y fácil de mantener.