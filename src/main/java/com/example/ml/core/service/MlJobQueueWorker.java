package com.example.ml.core.service;

import com.example.ml.core.pipeline.MlJobProcessingPipeline;
import com.example.ml.core.port.outgoing.MlJobDatabasePort;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class MlJobQueueWorker {
    private final MlJobDatabasePort databasePort;
    private final MlJobProcessingPipeline pipeline;
    private final MlJobQueueProperties properties;

    private ScheduledExecutorService executor;

    @EventListener(ApplicationReadyEvent.class)
    public synchronized void start() {
        if (executor != null) {
            return;
        }

        executor = Executors.newScheduledThreadPool(properties.workers(),
                Thread.ofPlatform().name("ml-queue-", 0).factory());
        for (int i = 0; i < properties.workers(); i++) {
            executor.scheduleWithFixedDelay(this::processNextJob,
                    0,
                    properties.pollIntervalMs(),
                    TimeUnit.MILLISECONDS);
        }
    }

    private void processNextJob() {
        try {
            databasePort.claimNext().ifPresent(pipeline::processJob);
        } catch (Exception e) {
            log.error("Failed to process next job", e);
        }
    }

    @PreDestroy
    public synchronized void stop() {
        if (executor != null) {
            executor.close();
            executor = null;
        }
    }
}
