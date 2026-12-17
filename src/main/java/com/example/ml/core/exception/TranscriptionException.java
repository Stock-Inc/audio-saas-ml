package com.example.ml.core.exception;

public class TranscriptionException extends BusinessException {
    public TranscriptionException(String message) {
        super(ErrorCode.TRANSCRIPTION_FAILED, message);
    }

    public TranscriptionException(String message, Throwable cause) {
        super(ErrorCode.TRANSCRIPTION_FAILED, message, cause);
    }
}
