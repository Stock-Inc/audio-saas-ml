package com.example.ml.infrastructure.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

public record QwenChatRequest(
        String model,
        boolean stream,
        @JsonProperty("reasoning_effort")
        String reasoningEffort,
        @JsonProperty("response_format") @JsonInclude(JsonInclude.Include.NON_NULL)
        ResponseFormat responseFormat,
        List<Message> messages
) {

    public record ResponseFormat(String type) {
    }

    public record Message(String role, String content) {
    }
}
