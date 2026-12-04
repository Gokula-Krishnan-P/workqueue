
package com.workquene.workquene.repository;

import com.workquene.workquene.entity.Job;
import com.workquene.workquene.entity.JobStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByStatus(JobStatus status);

    List<Job> findByStatusAndNextRetryAtLessThanEqual(
            JobStatus status,
            LocalDateTime nextRetryAt
    );

    // Atomically claim a pending job.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
        UPDATE Job j
        SET j.status = :processing,
            j.processingStartedAt = CURRENT_TIMESTAMP,
            j.updatedAt = CURRENT_TIMESTAMP
        WHERE j.id = :id
          AND j.status = :pending
    """)
    int claimPendingJob(
            @Param("id") Long id,
            @Param("pending") JobStatus pending,
            @Param("processing") JobStatus processing
    );

    // Recover stuck jobs when retry attempts remain.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
        UPDATE Job j
        SET j.status = :pending,
            j.retryCount = j.retryCount + 1,
            j.nextRetryAt = :now,
            j.processingStartedAt = null,
            j.failureReason = 'Worker timed out; retry scheduled',
            j.updatedAt = :now
        WHERE j.status = :processing
          AND j.processingStartedAt <= :cutoff
          AND j.retryCount < :lastRetryCount
    """)
    int recoverStuckJobs(
            @Param("processing") JobStatus processing,
            @Param("pending") JobStatus pending,
            @Param("cutoff") LocalDateTime cutoff,
            @Param("now") LocalDateTime now,
            @Param("lastRetryCount") int lastRetryCount
    );

    // Permanently fail stuck jobs when retry attempts are exhausted.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Transactional
    @Query("""
        UPDATE Job j
        SET j.status = :failed,
            j.retryCount = j.retryCount + 1,
            j.nextRetryAt = null,
            j.processingStartedAt = null,
            j.failureReason = 'Worker timed out; retry limit reached',
            j.updatedAt = :now
        WHERE j.status = :processing
          AND j.processingStartedAt <= :cutoff
          AND j.retryCount >= :lastRetryCount
    """)
    int failStuckJobs(
            @Param("processing") JobStatus processing,
            @Param("failed") JobStatus failed,
            @Param("cutoff") LocalDateTime cutoff,
            @Param("now") LocalDateTime now,
            @Param("lastRetryCount") int lastRetryCount
    );
}
