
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

    @Modifying
    @Transactional
    @Query("""
        UPDATE Job j
        SET j.status = :processing
        WHERE j.id = :id AND j.status = :pending
    """)
    int claimPendingJob(
            @Param("id") Long id,
            @Param("pending") JobStatus pending,
            @Param("processing") JobStatus processing
    );
}
