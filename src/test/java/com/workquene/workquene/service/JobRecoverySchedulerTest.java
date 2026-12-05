
package com.workquene.workquene.service;

import com.workquene.workquene.entity.Job;
import com.workquene.workquene.entity.JobStatus;
import com.workquene.workquene.repository.JobRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobRecoverySchedulerTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private JobWorker jobWorker;

    @InjectMocks
    private JobRecoveryScheduler scheduler;


    // Test 1: Pending job should be claimed and dispatched
    @Test
    void shouldClaimAndProcessPendingJob() {

        Job job = createJob(1L);

        when(jobRepository.findByStatusAndNextRetryAtLessThanEqual(
                eq(JobStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of(job));

        when(jobRepository.claimPendingJob(
                1L,
                JobStatus.PENDING,
                JobStatus.PROCESSING
        )).thenReturn(1);

        scheduler.recoverPendingJobs();

        verify(jobRepository).claimPendingJob(
                1L,
                JobStatus.PENDING,
                JobStatus.PROCESSING
        );

        verify(jobWorker).processJob(1L);
    }


    // Test 2: Job should not be processed if claiming fails
    @Test
    void shouldNotProcessJobWhenClaimFails() {

        Job job = createJob(2L);

        when(jobRepository.findByStatusAndNextRetryAtLessThanEqual(
                eq(JobStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of(job));

        when(jobRepository.claimPendingJob(
                2L,
                JobStatus.PENDING,
                JobStatus.PROCESSING
        )).thenReturn(0);

        scheduler.recoverPendingJobs();

        verify(jobRepository).claimPendingJob(
                2L,
                JobStatus.PENDING,
                JobStatus.PROCESSING
        );

        verifyNoInteractions(jobWorker);
    }


    // Test 3: Scheduler should recover stuck jobs
    @Test
    void shouldRecoverStuckJobs() {

        scheduler.recoverPendingJobs();

        verify(jobRepository).recoverStuckJobs(
                eq(JobStatus.PROCESSING),
                eq(JobStatus.PENDING),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(2)
        );

        verify(jobRepository).failStuckJobs(
                eq(JobStatus.PROCESSING),
                eq(JobStatus.FAILED),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(2)
        );
    }


    // Test 4: Scheduler should do nothing when no pending jobs exist
    @Test
    void shouldNotProcessAnythingWhenNoPendingJobsExist() {

        when(jobRepository.findByStatusAndNextRetryAtLessThanEqual(
                eq(JobStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of());

        scheduler.recoverPendingJobs();

        verify(jobRepository, never()).claimPendingJob(
                anyLong(),
                any(JobStatus.class),
                any(JobStatus.class)
        );

        verifyNoInteractions(jobWorker);
    }


    // Helper method to create a job with an ID
    private Job createJob(Long id) {

        Job job = new Job();

        ReflectionTestUtils.setField(job, "id", id);

        job.setTaskName("SEND_EMAIL");
        job.setPayload("Test payload");
        job.setStatus(JobStatus.PENDING);
        job.setRetryCount(0);
        job.setNextRetryAt(LocalDateTime.now());

        return job;
    }
}
