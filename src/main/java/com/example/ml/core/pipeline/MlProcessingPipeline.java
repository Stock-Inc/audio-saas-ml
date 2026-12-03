package com.example.ml.core.pipeline;

import com.example.ml.core.exception.AnalysisException;
import com.example.ml.core.exception.TranscriptionException;
import com.example.ml.core.model.MlJob;
import com.example.ml.core.model.MlJobStatus;
import com.example.ml.core.model.MlResult;
import com.example.ml.core.port.outgoing.AnalysisClientPort;
import com.example.ml.core.port.outgoing.MessageBrokerPort;
import com.example.ml.core.port.outgoing.MlJobDatabasePort;
import com.example.ml.core.port.outgoing.SttClientPort;
import com.example.ml.core.port.outgoing.TranscriptCorrectionPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "ml.processing", name = "mock-enabled", havingValue = "false", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class MlProcessingPipeline implements MlJobProcessingPipeline {

    private final MlJobDatabasePort databasePort;
    private final SttClientPort sttClientPort;
    private final TranscriptCorrectionPort transcriptCorrectionPort;
    private final MessageBrokerPort messageBrokerPort;
    private final AnalysisClientPort analysisClientPort;

    @Async
    @Override
    public void processJobAsync(MlJob job) {
        try {
            job.changeStatus(MlJobStatus.TRANSCRIBING);
            databasePort.save(job);

            log.info("Start transcribing job '{}'", job.getJobId());
            MlResult.Transcript rawTranscript = transcribe(job);
            log.info("Start correcting transcript for job '{}'", job.getJobId());
            MlResult.Transcript transcript = transcriptCorrectionPort.correct(rawTranscript);
            job.changeResult(new MlResult(transcript, null));

            MlResult.Analysis analysis = null;
            if (job.isSummary() || job.isTasks()) {
                job.changeStatus(MlJobStatus.ANALYSING);
                databasePort.save(job);
                log.info("Start analysing job '{}'", job.getJobId());
                analysis = analyze(job, transcript);
            }

            job.complete(new MlResult(transcript, analysis));
            databasePort.save(job);
            log.info("Job '{}' completed", job.getJobId());

        } catch (Exception e) {
            log.error("Processing failed for job '{}' (status {})", job.getJobId(), job.getStatus(), e);
            job.changeStatus(MlJobStatus.FAILED);
            databasePort.save(job);
        }

        messageBrokerPort.publish(job);
    }

    private MlResult.Transcript transcribe(MlJob job) {
        try {
            return sttClientPort.transcribe(job.getFileUrl(), job.isDiarization());
        } catch (RuntimeException e) {
            throw new TranscriptionException("Transcription failed for job " + job.getJobId(), e);
        }
    }

    private MlResult.Analysis analyze(MlJob job, MlResult.Transcript transcript) {
        try {
            return analysisClientPort.analyze(transcript, job.isSummary(), job.isTasks());
        } catch (AnalysisException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AnalysisException("Analysis failed for job " + job.getJobId(), e);
        }
    }
}
