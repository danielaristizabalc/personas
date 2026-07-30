package com.example.resilient_api.infrastructure.adapters.reportregistrationadapter.dto;

public record ReportRegistrationRequest(Long bootcampId, String nombre, String correo) {
}