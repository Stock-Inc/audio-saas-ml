package com.example.ml.infrastructure.client.util;

import com.example.ml.core.exception.AnalysisException;
import com.example.ml.core.model.MlResult;
import com.example.ml.infrastructure.client.dto.QwenChatResponse;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

final class QwenTranscriptFormat {
    private QwenTranscriptFormat() {}

    static String forCorrection(MlResult.Transcript transcript) {
        validate(transcript);
        StringJoiner lines = new StringJoiner("\n");
        for (MlResult.Segment segment : transcript.segments()) {
            lines.add(segment.id() + "|" + lineText(segment.text()));
        }
        return lines.toString();
    }

    static String forAnalysis(MlResult.Transcript transcript) {
        validate(transcript);
        Map<String, String> speakerIds = new HashMap<>();
        StringJoiner lines = new StringJoiner("\n");
        for (MlResult.Segment segment : transcript.segments()) {
            String speakerId = speakerIds.computeIfAbsent(segment.speaker(), ignored -> "s" + speakerIds.size());
            lines.add(segment.id() + "|" + speakerId + "|" + lineText(segment.text()));
        }
        return lines.toString();
    }

    private static void validate(MlResult.Transcript transcript) {
        if (transcript == null || transcript.segments() == null) {
            throw new AnalysisException("Invalid transcript: missing segments");
        }
        Set<Integer> ids = new HashSet<>();
        for (MlResult.Segment segment : transcript.segments()) {
            if (segment == null || segment.id() == null || !ids.add(segment.id()) || segment.text() == null) {
                throw new AnalysisException("Invalid transcript: missing or duplicate id, or missing text");
            }
        }
    }

    private static String lineText(String text) {
        return text.replaceAll("\\R", " ");
    }

    static String content(QwenChatResponse response) {
        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().getFirst() == null) {
            throw new AnalysisException("Invalid Qwen response: missing choices");
        }
        QwenChatResponse.Choice choice = response.choices().getFirst();
        if (choice.finishReason() != null && !"stop".equals(choice.finishReason())) {
            throw new AnalysisException("Invalid Qwen response: completion did not finish normally");
        }
        if (choice.message() == null || choice.message().content() == null || choice.message().content().isBlank()) {
            throw new AnalysisException("Invalid Qwen response: missing message content");
        }
        return choice.message().content();
    }
}
