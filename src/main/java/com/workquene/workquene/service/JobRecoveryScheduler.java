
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
                        "Picked up job: " + job.getId());

                jobWorker.processJob(job.getId());
            }
        }
    }
}
