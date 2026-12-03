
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

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() ->
                        new RuntimeException("Job not found"));

        try {
            job.setStatus(JobStatus.PROCESSING);
            jobRepository.save(job);

            int attempt = job.getRetryCount() + 1;

            System.out.println(
                    "Processing job: " + jobId +
                            ", Attempt: " + attempt
            );

            // Simulate job execution
            Thread.sleep(3000);

            // Simulate failure for testing
            if (job.getPayload() != null &&
                    job.getPayload().contains("FAIL")) {
                throw new RuntimeException(
                        "Simulated job failure");
            }

            job.setStatus(JobStatus.COMPLETED);
            job.setNextRetryAt(null);

            jobRepository.save(job);

            System.out.println(
                    "Job completed: " + jobId);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            job.setStatus(JobStatus.FAILED);
            jobRepository.save(job);

            System.out.println(
                    "Job interrupted: " + jobId);

        } catch (Exception e) {

            job.setRetryCount(job.getRetryCount() + 1);

            System.out.println(
                    "Job failed: " + e.getMessage());

            if (job.getRetryCount() >= MAX_ATTEMPTS) {

                job.setStatus(JobStatus.FAILED);
                job.setNextRetryAt(null);

                System.out.println(
                        "Maximum attempts reached: " + jobId);

            } else {

                long delaySeconds =
                        5L * (1L << (job.getRetryCount() - 1));

                job.setStatus(JobStatus.PENDING);

                job.setNextRetryAt(
                        LocalDateTime.now().plusSeconds(delaySeconds)
                );

                System.out.println(
                        "Retry scheduled after " +
                                delaySeconds + " seconds"
                );
            }

            jobRepository.save(job);
        }
    }
}
