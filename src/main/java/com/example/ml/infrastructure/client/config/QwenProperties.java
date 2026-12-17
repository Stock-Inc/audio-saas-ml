package com.example.ml.infrastructure.client.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties(prefix = "ml.qwen")
public record QwenProperties(
        URI url,
        String model,
        Duration readTimeout,
        Duration connectTimeout,
        String apiKey,
        Resource basePrompt,
        Resource summaryPrompt,
        Resource tasksPrompt,
        Resource outputPrompt,
        String analysisReasoningEffort
) {
}
