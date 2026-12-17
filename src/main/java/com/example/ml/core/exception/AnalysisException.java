package com.example.ml.core.exception;

public class AnalysisException extends BusinessException {
    public AnalysisException(String message) {
        super(ErrorCode.ANALYSIS_FAILED, message);
    }

    public AnalysisException(String message, Throwable cause) {
        super(ErrorCode.ANALYSIS_FAILED, message, cause);
    }
}
