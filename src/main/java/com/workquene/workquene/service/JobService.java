
package com.workquene.workquene.service;

import com.workquene.workquene.entity.Job;
import com.workquene.workquene.repository.JobRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final JobWorker jobWorker;

    public JobService(JobRepository jobRepository,
                      JobWorker jobWorker) {
        this.jobRepository = jobRepository;
        this.jobWorker = jobWorker;
    }

    // Submit a job
    public Job submitJob(Job job) {

        Job savedJob = jobRepository.save(job);

        // Send job to background worker
        jobWorker.processJob(savedJob.getId());

        return savedJob;
    }

    // Retrieve all jobs
    public List<Job> getAllJobs() {
        return jobRepository.findAll();
    }

    // Retrieve job by ID
    public Optional<Job> getJobById(Long id) {
        return jobRepository.findById(id);
    }
}
