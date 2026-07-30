package com.example.resilient_api.infrastructure.adapters.bootcampvalidatoradapter.dto;

import com.example.resilient_api.domain.model.BootcampValidationItem;

import java.util.List;

public record BootcampValidationResponse(String code, String message, String date, Data data) {

    public record Data(List<BootcampValidationItem> bootcamps) {
    }
}