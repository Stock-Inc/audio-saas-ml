package com.example.ml.infrastructure.client.dto;

import java.util.List;
import java.util.regex.Pattern;

public record QwenAnalysisResponse(
        String summary,
        List<String> topics,
        List<String> keyPoints,
        List<String> decisions,
        List<Task> tasks
) {
    public record Task(
            String text,
            String assignee
    ) {
        private static final Pattern SPEAKER_LABEL = Pattern.compile("(?iU)\\bs[0-9]+\\b");

        public Task {
            if (assignee != null && (assignee.isBlank() || SPEAKER_LABEL.matcher(assignee).find())) {
                assignee = null;
            }
        }
    }
}
