
package com.workquene.workquene.service;

import com.workquene.workquene.entity.Job;
import com.workquene.workquene.entity.JobStatus;
import com.workquene.workquene.repository.JobRepository;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class JobWorker {

    private static final int MAX_ATTEMPTS = 3;

    private final JobRepository jobRepository;

    public JobWorker(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Async
    public void processJob(Long jobId) {

        Job job = jobRepository.findById(jobId).orElse(null);

        if (job == null) {
            System.err.println(
                    "Cannot process job. Job not found: " + jobId
            );
            return;
        }

        // Only process jobs successfully claimed by the scheduler.
        if (job.getStatus() != JobStatus.PROCESSING) {
            System.out.println(
                    "Skipping job " + jobId +
                            " because its status is " + job.getStatus()
            );
            return;
        }

        try {

            int attempt = job.getRetryCount() + 1;

            System.out.println(
                    "Processing job: " + jobId +
                            ", Attempt: " + attempt
            );

            // Simulate job execution.
            Thread.sleep(3000);

            // Simulate failure for testing.
            if (job.getPayload() != null &&
                    job.getPayload().contains("FAIL")) {

                throw new RuntimeException(
                        "Simulated job failure"
                );
            }

            job.setStatus(JobStatus.COMPLETED);
            job.setFailureReason(null);
            job.setNextRetryAt(null);
            job.setProcessingStartedAt(null);

            jobRepository.save(job);

            System.out.println(
                    "Job completed successfully: " + jobId
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            handleFailure(job, "Job execution was interrupted");

        } catch (Exception e) {

            String reason = e.getMessage();

            if (reason == null || reason.isBlank()) {
                reason = e.getClass().getSimpleName();
            }

            handleFailure(job, reason);
        }
    }

    private void handleFailure(Job job, String reason) {

        job.setRetryCount(job.getRetryCount() + 1);
        job.setFailureReason(limitMessage(reason));
        job.setProcessingStartedAt(null);

        System.err.println(
                "Job " + job.getId() +
                        " failed: " + reason
        );

        if (job.getRetryCount() >= MAX_ATTEMPTS) {

            job.setStatus(JobStatus.FAILED);
            job.setNextRetryAt(null);

            System.err.println(
                    "Maximum attempts reached for job: " +
                            job.getId()
            );

        } else {

            long delaySeconds =
                    5L * (1L << (job.getRetryCount() - 1));

            job.setStatus(JobStatus.PENDING);

            job.setNextRetryAt(
                    LocalDateTime.now().plusSeconds(delaySeconds)
            );

            System.out.println(
                    "Retry scheduled for job " + job.getId() +
                            " after " + delaySeconds + " seconds"
            );
        }

        jobRepository.save(job);
    }

    private String limitMessage(String message) {

        int maxLength = 2000;

        if (message.length() > maxLength) {
            return message.substring(0, maxLength);
        }

        return message;
    }
}
