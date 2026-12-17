package com.example.ml.core.exception;

import java.util.UUID;

public class JobNotFoundException extends BusinessException {
    public JobNotFoundException(UUID jobId) {
        super(ErrorCode.JOB_NOT_FOUND, "Job not found: " + jobId);
    }
}
