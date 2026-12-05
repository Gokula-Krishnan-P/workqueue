
package com.workquene.workquene.service;

import com.workquene.workquene.entity.Job;
import com.workquene.workquene.entity.JobStatus;
import com.workquene.workquene.repository.JobRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobWorkerTest {

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private JobWorker jobWorker;

    @Test
    void shouldCompleteJobSuccessfully() {

        Job job = new Job();

        job.setTaskName("SEND_EMAIL");
        job.setPayload("Send welcome email");
        job.setStatus(JobStatus.PROCESSING);
        job.setRetryCount(0);
        job.setProcessingStartedAt(LocalDateTime.now());

        when(jobRepository.findById(1L))
                .thenReturn(Optional.of(job));

        jobWorker.processJob(1L);

        assertEquals(JobStatus.COMPLETED, job.getStatus());
        assertEquals(0, job.getRetryCount());
        assertNull(job.getFailureReason());
        assertNull(job.getProcessingStartedAt());
        assertNull(job.getNextRetryAt());

        verify(jobRepository).save(job);
    }

    @Test
    void shouldScheduleRetryWhenJobFails() {

        Job job = new Job();

        job.setTaskName("SEND_EMAIL");
        job.setPayload("FAIL - simulate an error");
        job.setStatus(JobStatus.PROCESSING);
        job.setRetryCount(0);
        job.setProcessingStartedAt(LocalDateTime.now());

        when(jobRepository.findById(2L))
                .thenReturn(Optional.of(job));

        jobWorker.processJob(2L);

        assertEquals(JobStatus.PENDING, job.getStatus());
        assertEquals(1, job.getRetryCount());

        assertEquals(
                "Simulated job failure",
                job.getFailureReason()
        );

        assertNotNull(job.getNextRetryAt());
        assertTrue(job.getNextRetryAt().isAfter(LocalDateTime.now()));

        assertNull(job.getProcessingStartedAt());

        verify(jobRepository).save(job);
    }

    @Test
    void shouldMarkJobFailedAfterMaximumAttempts() {

        Job job = new Job();

        job.setTaskName("SEND_EMAIL");
        job.setPayload("FAIL - simulate an error");
        job.setStatus(JobStatus.PROCESSING);
        job.setRetryCount(2);
        job.setProcessingStartedAt(LocalDateTime.now());

        when(jobRepository.findById(3L))
                .thenReturn(Optional.of(job));

        jobWorker.processJob(3L);

        assertEquals(JobStatus.FAILED, job.getStatus());
        assertEquals(3, job.getRetryCount());

        assertEquals(
                "Simulated job failure",
                job.getFailureReason()
        );

        assertNull(job.getNextRetryAt());
        assertNull(job.getProcessingStartedAt());

        verify(jobRepository).save(job);
    }

    @Test
    void shouldHandleMissingJobSafely() {

        when(jobRepository.findById(99L))
                .thenReturn(Optional.empty());

        jobWorker.processJob(99L);

        verify(jobRepository).findById(99L);
        verify(jobRepository, never()).save(any(Job.class));
    }
}
