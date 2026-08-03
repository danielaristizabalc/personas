package com.example.resilient_api.infrastructure.entrypoints;

import com.example.resilient_api.infrastructure.entrypoints.dto.BootcampEnrollmentRequest;
import com.example.resilient_api.infrastructure.entrypoints.dto.UserDTO;
import com.example.resilient_api.infrastructure.entrypoints.handler.BootcampEnrollmentHandlerImpl;
import com.example.resilient_api.infrastructure.entrypoints.handler.UserHandlerImpl;
import com.example.resilient_api.infrastructure.entrypoints.util.APIResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class RouterRest {
    @Bean
    @RouterOperation(
        path = "/user",
        beanClass = UserHandlerImpl.class,
        beanMethod = "createUser",
        operation = @Operation(
            operationId = "createUser",
            summary = "Crear usuario",
            description = "Registra un usuario y retorna un mensaje de confirmación.",
            tags = {"Users"},
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                required = true,
                content = @Content(schema = @Schema(implementation = UserDTO.class))
            ),
            responses = {
                @ApiResponse(
                    responseCode = "201",
                    description = "Usuario creado exitosamente",
                    content = @Content(schema = @Schema(implementation = String.class))
                ),
                @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida",
                    content = @Content(schema = @Schema(implementation = APIResponse.class))
                ),
                @ApiResponse(
                    responseCode = "500",
                    description = "Error interno",
                    content = @Content(schema = @Schema(implementation = APIResponse.class))
                )
            }
        )
    )
    public RouterFunction<ServerResponse> routerFunction(UserHandlerImpl userHandler) {
        return route(POST("/user"), userHandler::createUser);
    }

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
            },
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                required = true,
                content = @Content(schema = @Schema(implementation = BootcampEnrollmentRequest.class))
            ),
            responses = {
                @ApiResponse(
                    responseCode = "201",
                    description = "Inscripción a bootcamps realizada exitosamente",
                    content = @Content(schema = @Schema(implementation = String.class))
                ),
                @ApiResponse(
                    responseCode = "400",
                    description = "Solicitud inválida",
                    content = @Content(schema = @Schema(implementation = APIResponse.class))
                ),
                @ApiResponse(
                    responseCode = "500",
                    description = "Error interno",
                    content = @Content(schema = @Schema(implementation = APIResponse.class))
                )
            }
        )
    )
    public RouterFunction<ServerResponse> bootcampRouterFunction(BootcampEnrollmentHandlerImpl bootcampEnrollmentHandler) {
        return route(POST("/users/{userId}/bootcamps"), bootcampEnrollmentHandler::enrollUserInBootcamps);
    }
}
