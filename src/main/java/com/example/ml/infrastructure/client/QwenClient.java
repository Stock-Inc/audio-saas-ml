package com.example.ml.infrastructure.client;

import com.example.ml.core.model.MlResult;
import com.example.ml.core.port.outgoing.AnalysisClientPort;
import com.example.ml.core.port.outgoing.TranscriptCorrectionPort;
import com.example.ml.infrastructure.client.dto.QwenChatRequest;
import com.example.ml.infrastructure.client.dto.QwenChatResponse;
import com.example.ml.infrastructure.client.util.QwenAnalysisCodec;
import com.example.ml.infrastructure.client.util.QwenCorrectionCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(prefix = "ml.processing", name = "mock-enabled", havingValue = "false", matchIfMissing = true)
@RequiredArgsConstructor
public class QwenClient implements AnalysisClientPort, TranscriptCorrectionPort {

    private final RestClient qwenRestClient;
    private final QwenAnalysisCodec codec;
    private final QwenCorrectionCodec correctionCodec;

    @Override
    public MlResult.Transcript correct(MlResult.Transcript transcript) {
        QwenChatRequest request = correctionCodec.createRequest(transcript);
        if (transcript.segments().isEmpty()) {
            return transcript;
        }
        return correctionCodec.toTranscript(complete(request), transcript);
    }

    @Override
    public MlResult.Analysis analyze(MlResult.Transcript transcript, boolean summary, boolean tasks) {
        if (!summary && !tasks) {
            return null;
        }

        QwenChatRequest request = codec.createRequest(transcript, summary, tasks);
        QwenChatResponse response = complete(request);
        return codec.toAnalysis(response, summary, tasks);
    }

    private QwenChatResponse complete(QwenChatRequest request) {
        return qwenRestClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(QwenChatResponse.class);
    }
}
