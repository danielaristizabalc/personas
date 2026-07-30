package com.example.resilient_api.infrastructure.entrypoints.dto;

import java.util.List;

public record BootcampEnrollmentRequest(List<Long> idBootcamps) {
}