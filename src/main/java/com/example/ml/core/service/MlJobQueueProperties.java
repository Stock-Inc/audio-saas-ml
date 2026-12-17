package com.example.ml.core.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ml.queue")
public record MlJobQueueProperties(
        int workers,
        long pollIntervalMs
) {
    public MlJobQueueProperties {
        if (workers < 1 || pollIntervalMs < 1) {
            throw new IllegalArgumentException("Queue workers and poll interval must be positive");
        }
    }
}
