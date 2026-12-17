package com.example.ml.core.exception;

import java.util.UUID;

public class FileReadException extends BusinessException {
    public FileReadException(UUID jobId, Throwable cause) {
        super(ErrorCode.FILE_READ_FAILED, "Failed to read upload for job " + jobId, cause);
    }
}
