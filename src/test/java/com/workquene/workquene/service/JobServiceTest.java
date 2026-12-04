
package com.workquene.workquene.service;

import com.workquene.workquene.dto.JobRequest;
import com.workquene.workquene.entity.Job;
import com.workquene.workquene.exception.ResourceNotFoundException;
import com.workquene.workquene.repository.JobRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private JobService jobService;

    @Test
    void shouldSubmitJobSuccessfully() {

        JobRequest request = new JobRequest();
        request.setTaskName("SEND_EMAIL");
        request.setPayload("Send welcome email");

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Job result = jobService.submitJob(request);

        assertEquals("SEND_EMAIL", result.getTaskName());
        assertEquals("Send welcome email", result.getPayload());

        verify(jobRepository).save(any(Job.class));
    }

    @Test
    void shouldReturnAllJobs() {

        Job job1 = new Job();
        job1.setTaskName("SEND_EMAIL");

        Job job2 = new Job();
        job2.setTaskName("GENERATE_REPORT");

        when(jobRepository.findAll())
                .thenReturn(List.of(job1, job2));

        List<Job> result = jobService.getAllJobs();

        assertEquals(2, result.size());
        assertEquals("SEND_EMAIL", result.get(0).getTaskName());
        assertEquals("GENERATE_REPORT", result.get(1).getTaskName());

        verify(jobRepository).findAll();
    }

    @Test
    void shouldReturnJobWhenIdExists() {

        Job job = new Job();
        job.setTaskName("SEND_EMAIL");

        when(jobRepository.findById(1L))
                .thenReturn(Optional.of(job));

        Job result = jobService.getJobById(1L);

        assertNotNull(result);
        assertEquals("SEND_EMAIL", result.getTaskName());

        verify(jobRepository).findById(1L);
    }

    @Test
    void shouldThrowExceptionWhenJobDoesNotExist() {

        when(jobRepository.findById(99999L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () -> jobService.getJobById(99999L)
                );

        assertEquals(
                "Job not found with ID: 99999",
                exception.getMessage()
        );

        verify(jobRepository).findById(99999L);
    }
}
