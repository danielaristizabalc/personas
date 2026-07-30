package com.example.resilient_api.domain.enums;

import static com.example.resilient_api.domain.constants.Constants.BOOTCAMPS_PARAM;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TechnicalMessage {

    INTERNAL_ERROR("500", "Algo salió mal, por favor intente nuevamente", ""),
    INTERNAL_ERROR_IN_ADAPTERS("PRC501", "Ocurrió un error en los adaptadores, por favor intente nuevamente", ""),
    INVALID_REQUEST("400", "Solicitud inválida, verifique los datos", ""),
    INVALID_PARAMETERS(INVALID_REQUEST.getCode(), "Parámetros inválidos, verifique los datos", ""),
    INVALID_BOOTCAMP_REQUEST("400", "Solicitud de bootcamps inválida, verifique los datos", BOOTCAMPS_PARAM),
    INVALID_EMAIL("403", "Correo electrónico inválido, verifique la información", "email"),
    INVALID_MESSAGE_ID("404", "Message ID inválido, verifique la información", "messageId"),
    UNSUPPORTED_OPERATION("501", "Método no soportado, por favor intente nuevamente", ""),
    USER_CREATED("201", "Usuario creado exitosamente", ""),
    BOOTCAMPS_ENROLLED("201", "Inscripción a bootcamps realizada exitosamente", ""),
    USER_NOT_FOUND("404", "Usuario no encontrado, verifique la información", "userId"),
    BOOTCAMP_NOT_FOUND("404", "Bootcamp no encontrado, verifique la información", BOOTCAMPS_PARAM),
    BOOTCAMP_ALREADY_ASSIGNED("400", "El bootcamp ya está asignado al usuario", BOOTCAMPS_PARAM),
    MAX_BOOTCAMPS_EXCEEDED("400", "Un usuario solo puede estar inscrito en máximo 5 bootcamps al tiempo", BOOTCAMPS_PARAM),
    BOOTCAMP_OVERLAP("400", "Las fechas del bootcamp se traslapan con una inscripción existente", BOOTCAMPS_PARAM),
    ADAPTER_RESPONSE_NOT_FOUND("404-0", "Respuesta del adaptador no encontrada, verifique la información", ""),
    USER_ALREADY_EXISTS("400", "El usuario ya está registrado.", "");

    private final String code;
    private final String message;
    private final String param;
}