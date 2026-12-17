package com.example.ml.infrastructure.api.dto;

import com.example.ml.core.exception.ErrorCode;

public record ErrorResponseDTO(
        ErrorCode code,
        String message
) {
}
