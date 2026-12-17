package com.example.ml.infrastructure.data.storage;

import com.example.ml.infrastructure.data.entity.MlJobEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface SpringDataMlJobRepository extends JpaRepository<MlJobEntity, UUID> {
    @Query(value = """
        SELECT * FROM ml_jobs
        WHERE status = 'QUEUED'
        ORDER BY created_at, job_id
        LIMIT 1
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    Optional<MlJobEntity> lockNextQueued();

    @Query("""
        SELECT e FROM MlJobEntity e
        WHERE e.jobId = :jobId
        AND e.status = com.example.ml.core.model.MlJobStatus.COMPLETED
        """)
    Optional<MlJobEntity> findCompletedById(UUID jobId);
}
