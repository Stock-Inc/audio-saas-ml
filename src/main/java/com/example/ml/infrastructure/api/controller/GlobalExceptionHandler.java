package com.example.ml.infrastructure.api.controller;

import com.example.ml.core.exception.BusinessException;
import com.example.ml.core.exception.ErrorCode;
import com.example.ml.infrastructure.api.dto.ErrorResponseDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessException(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        if (code == ErrorCode.INVALID_REQUEST || code == ErrorCode.JOB_NOT_FOUND) {
            return ResponseEntity.badRequest().body(new ErrorResponseDTO(code, e.getMessage()));
        }
        if (code == ErrorCode.RESULT_UNAVAILABLE) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponseDTO(code, e.getMessage()));
        }
        log.error("Request failed with code {}", code, e);
        return ResponseEntity.internalServerError().body(new ErrorResponseDTO(code, "Internal server error"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleUnexpectedException(Exception e) {
        log.error("Unexpected request failure", e);
        return ResponseEntity.internalServerError()
                .body(new ErrorResponseDTO(ErrorCode.INTERNAL_ERROR, "Internal server error"));
    }
}
