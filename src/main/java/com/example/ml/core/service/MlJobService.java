package com.example.ml.core.service;

import com.example.ml.core.exception.FileReadException;
import com.example.ml.core.exception.InvalidRequestException;
import com.example.ml.core.exception.JobNotFoundException;
import com.example.ml.core.exception.ResultUnavailableException;
import com.example.ml.core.model.MlJob;
import com.example.ml.core.model.MlJobStatus;
import com.example.ml.core.pipeline.MlJobProcessingPipeline;
import com.example.ml.core.port.outgoing.FileStoragePort;
import com.example.ml.core.port.outgoing.MlJobDatabasePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MlJobService {
    private final MlJobDatabasePort databasePort;
    private final FileStoragePort fileStoragePort;
    private final MlJobProcessingPipeline pipeline;

    public MlJob createJob(CreateMlJobCommand command) {
        if (command == null || command.requestId() == null || command.recordId() == null) {
            throw new InvalidRequestException("requestId and recordId are required");
        }
        UUID jobId = command.requestId();
        MultipartFile file = command.file();
        if (file == null || file.isEmpty()) {
            throw new InvalidRequestException("Upload file is empty");
        }

        String fileUrl;
        try (InputStream inputStream = file.getInputStream()) {
            fileUrl = fileStoragePort.save(inputStream, jobId);
        } catch (IOException e) {
            throw new FileReadException(jobId, e);
        }


        // TODO: mapper
        MlJob job = MlJob.builder()
                .jobId(jobId)
                .recordId(command.recordId())
                .fileUrl(fileUrl)
                .fileName(file.getOriginalFilename())
                .fileContentType(file.getContentType())
                .diarization(command.diarization())
                .summary(command.summary())
                .tasks(command.tasks())
                .build();

        databasePort.save(job);
        pipeline.processJobAsync(job);
        log.info("Job '{}' with recordId '{}' accepted", job.getJobId(), job.getRecordId());
        return job;
    }

    public MlJob getJob(UUID jobId) {
        return databasePort.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));
    }

    public MlJob getCompletedJob(UUID jobId) {
        return databasePort.findCompletedById(jobId)
                .orElseThrow(() -> new ResultUnavailableException(jobId));
    }
}
