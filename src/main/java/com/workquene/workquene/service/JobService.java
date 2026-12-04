
package com.workquene.workquene.service;

import com.workquene.workquene.dto.JobRequest;
import com.workquene.workquene.entity.Job;
import com.workquene.workquene.exception.ResourceNotFoundException;
import com.workquene.workquene.repository.JobRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class JobService {

    private final JobRepository jobRepository;

    public JobService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    public Job submitJob(JobRequest request) {

        Job job = new Job();

        job.setTaskName(request.getTaskName());
        job.setPayload(request.getPayload());

        return jobRepository.save(job);
    }

    public List<Job> getAllJobs() {
        return jobRepository.findAll();
    }

    public Job getJobById(Long id) {

        return jobRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Job not found with ID: " + id
                        )
                );
    }
}
