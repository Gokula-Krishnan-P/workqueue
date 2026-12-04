package com.workquene.workquene.service;

import com.workquene.workquene.entity.Job;
import com.workquene.workquene.entity.JobStatus;
import com.workquene.workquene.repository.JobRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class JobRecoveryScheduler {

    private static final int MAX_ATTEMPTS = 3;
    private static final int STUCK_TIMEOUT_SECONDS = 60;

    private final JobRepository jobRepository;
    private final JobWorker jobWorker;

    public JobRecoveryScheduler(
            JobRepository jobRepository,
            JobWorker jobWorker) {

        this.jobRepository = jobRepository;
        this.jobWorker = jobWorker;
    }

    @Scheduled(fixedDelay = 2000, initialDelay = 2000)
    public void recoverPendingJobs() {

        recoverStuckJobs();

        List<Job> pendingJobs =
                jobRepository.findByStatusAndNextRetryAtLessThanEqual(
                        JobStatus.PENDING,
                        LocalDateTime.now()
                );

        for (Job job : pendingJobs) {

            int claimed = jobRepository.claimPendingJob(
                    job.getId(),
                    JobStatus.PENDING,
                    JobStatus.PROCESSING
            );

            if (claimed == 1) {

                System.out.println(
                        "Picked up job: " + job.getId()
                );

                jobWorker.processJob(job.getId());
            }
        }
    }

    private void recoverStuckJobs() {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime cutoff =
                now.minusSeconds(STUCK_TIMEOUT_SECONDS);

        int recovered = jobRepository.recoverStuckJobs(
                JobStatus.PROCESSING,
                JobStatus.PENDING,
                cutoff,
                now,
                MAX_ATTEMPTS - 1
        );

        int failed = jobRepository.failStuckJobs(
                JobStatus.PROCESSING,
                JobStatus.FAILED,
                cutoff,
                now,
                MAX_ATTEMPTS - 1
        );

        if (recovered > 0) {
            System.out.println(
                    "Recovered stuck jobs: " + recovered
            );
        }

        if (failed > 0) {
            System.out.println(
                    "Marked stuck jobs as FAILED: " + failed
            );
        }
    }
}
