
package com.workquene.workquene.controller;

import com.workquene.workquene.dto.JobRequest;
import com.workquene.workquene.entity.Job;
import com.workquene.workquene.service.JobService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping
    public ResponseEntity<Job> submitJob(
            @Valid @RequestBody JobRequest request) {

        Job savedJob = jobService.submitJob(request);

        return new ResponseEntity<>(
                savedJob,
                HttpStatus.CREATED
        );
    }

    @GetMapping
    public ResponseEntity<List<Job>> getAllJobs() {

        List<Job> jobs = jobService.getAllJobs();

        return ResponseEntity.ok(jobs);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Job> getJobById(
            @PathVariable Long id) {

        Job job = jobService.getJobById(id);

        return ResponseEntity.ok(job);
    }
}
