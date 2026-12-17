package com.example.ml.infrastructure.client.util;

import com.example.ml.core.exception.AnalysisException;
import com.example.ml.core.model.MlResult;
import com.example.ml.infrastructure.client.config.QwenProperties;
import com.example.ml.infrastructure.client.dto.QwenAnalysisResponse;
import com.example.ml.infrastructure.client.dto.QwenChatRequest;
import com.example.ml.infrastructure.client.dto.QwenChatResponse;
import com.example.ml.infrastructure.client.mapper.QwenAnalysisMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.type.LogicalType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.StringJoiner;

@Component
@ConditionalOnProperty(prefix = "ml.processing", name = "mock-enabled", havingValue = "false", matchIfMissing = true)
public class QwenAnalysisCodec {

    private final QwenProperties properties;
    private final ObjectMapper objectMapper;
    private final QwenAnalysisMapper mapper;
    private final String basePrompt;
    private final String summaryPrompt;
    private final String tasksPrompt;
    private final String outputPrompt;

    public QwenAnalysisCodec(QwenProperties properties, ObjectMapper objectMapper, QwenAnalysisMapper mapper)
            throws IOException {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.mapper = mapper;
        this.basePrompt = readPrompt(properties.basePrompt());
        this.summaryPrompt = readPrompt(properties.summaryPrompt());
        this.tasksPrompt = readPrompt(properties.tasksPrompt());
        this.outputPrompt = readPrompt(properties.outputPrompt());
    }

    public MlResult.Analysis toAnalysis(QwenChatResponse response, boolean summary, boolean tasks) {
        QwenAnalysisResponse result = parseResponse(response);
        if (summary && (result.summary() == null || result.topics() == null
                || result.keyPoints() == null || result.decisions() == null
                || result.topics().contains(null) || result.keyPoints().contains(null)
                || result.decisions().contains(null))) {
            throw invalidResponse("missing summary fields");
        }
        if (tasks && (result.tasks() == null || result.tasks().stream()
                .anyMatch(task -> task == null || task.text() == null))) {
            throw invalidResponse("missing task fields");
        }

        return mapper.toDomainAnalysis(result, summary, tasks);
    }

    public QwenChatRequest createRequest(MlResult.Transcript transcript, boolean summary, boolean tasks) {
        String input = QwenTranscriptFormat.forAnalysis(transcript);

        return new QwenChatRequest(
                properties.model(),
                false,
                properties.analysisReasoningEffort(),
                new QwenChatRequest.ResponseFormat("json_object"),
                List.of(
                        new QwenChatRequest.Message("system", systemPrompt(summary, tasks)),
                        new QwenChatRequest.Message("user", input)
                )
        );
    }

    private String systemPrompt(boolean summary, boolean tasks) {
        StringJoiner prompt = new StringJoiner("\n\n").add(basePrompt);
        ObjectNode example = objectMapper.createObjectNode();
        if (summary) {
            prompt.add(summaryPrompt);
            example.put("summary", "...");
            example.putArray("topics").add("...");
            example.putArray("keyPoints").add("...");
            example.putArray("decisions").add("...");
        }
        if (tasks) {
            prompt.add(tasksPrompt);
            example.putArray("tasks").addObject().put("text", "...").putNull("assignee");
        }
        prompt.add("This example shows only the response structure. Use [] for any list without evidence.\n" + example);
        return prompt.add(outputPrompt).toString();
    }

    private static String readPrompt(Resource resource) throws IOException {
        String prompt = resource.getContentAsString(StandardCharsets.UTF_8).stripTrailing();
        if (prompt.isEmpty()) {
            throw new IllegalStateException("Empty Qwen prompt: " + resource.getDescription());
        }
        return prompt;
    }

    private QwenAnalysisResponse parseResponse(QwenChatResponse response) {
        String content = QwenTranscriptFormat.content(response);
        QwenAnalysisResponse analysis = objectMapper.rebuild()
                .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
                .withCoercionConfig(LogicalType.Textual, config -> config
                        .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
                .build()
                .readerFor(QwenAnalysisResponse.class)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .readValue(content);
        if (analysis == null) {
            throw invalidResponse("empty analysis");
        }
        return analysis;
    }

    private static AnalysisException invalidResponse(String reason) {
        return new AnalysisException("Invalid Qwen response: " + reason);
    }
}
