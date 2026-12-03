package com.example.ml.core.exception;

public class FileStorageException extends BusinessException {
    public FileStorageException(String message, Throwable cause) {
        super(ErrorCode.FILE_STORAGE_FAILED, message, cause);
    }
}
