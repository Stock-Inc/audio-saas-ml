package com.example.ml.core.exception;

import java.util.UUID;

public class ResultUnavailableException extends BusinessException {
    public ResultUnavailableException(UUID jobId) {
        super(ErrorCode.RESULT_UNAVAILABLE, "Result unavailable for job " + jobId);
    }
}
