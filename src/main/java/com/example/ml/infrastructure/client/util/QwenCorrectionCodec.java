package com.example.ml.infrastructure.client.util;

import com.example.ml.core.exception.AnalysisException;
import com.example.ml.core.model.MlResult;
import com.example.ml.infrastructure.client.config.QwenProperties;
import com.example.ml.infrastructure.client.dto.QwenChatRequest;
import com.example.ml.infrastructure.client.dto.QwenChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "ml.processing", name = "mock-enabled", havingValue = "false", matchIfMissing = true)
@RequiredArgsConstructor
public class QwenCorrectionCodec {
    private final QwenProperties properties;

    public QwenChatRequest createRequest(MlResult.Transcript transcript) {
        String input = QwenTranscriptFormat.forCorrection(transcript);
        return new QwenChatRequest(properties.model(), false, "none", null,
                List.of(new QwenChatRequest.Message("system", properties.correctionPrompt()),
                        new QwenChatRequest.Message("user", input)));
    }

    public MlResult.Transcript toTranscript(QwenChatResponse response, MlResult.Transcript original) {
        Map<Integer, String> corrections = parseCorrections(QwenTranscriptFormat.content(response));
        List<MlResult.Segment> segments = new ArrayList<>();
        for (MlResult.Segment segment : original.segments()) {
            String text = corrections.remove(segment.id());
            if (text == null) {
                throw invalidResponse();
            }
            segments.add(new MlResult.Segment(segment.id(), segment.speaker(), segment.start(), segment.end(), text));
        }
        if (!corrections.isEmpty()) {
            throw invalidResponse();
        }
        return new MlResult.Transcript(List.copyOf(segments));
    }

    private static Map<Integer, String> parseCorrections(String content) {
        Map<Integer, String> corrections = new HashMap<>();
        for (String line : content.strip().split("\\R", -1)) {
            String[] fields = line.split("\\|", 2);
            if (fields.length != 2 || fields[1].isBlank()) {
                throw invalidResponse();
            }
            try {
                int id = Integer.parseInt(fields[0]);
                if (corrections.putIfAbsent(id, fields[1].stripLeading()) != null) {
                    throw invalidResponse();
                }
            } catch (NumberFormatException exception) {
                throw invalidResponse();
            }
        }
        return corrections;
    }

    private static AnalysisException invalidResponse() {
        return new AnalysisException("Invalid Qwen correction response: expected exactly one id|text line per original segment");
    }
}
