package com.example.ml.core.exception;

import java.util.UUID;

public class ResultPublishException extends BusinessException {
    public ResultPublishException(UUID jobId, String topic, Throwable cause) {
        super(ErrorCode.RESULT_PUBLISH_FAILED, "Failed to publish job " + jobId + " to " + topic, cause);
    }
}
