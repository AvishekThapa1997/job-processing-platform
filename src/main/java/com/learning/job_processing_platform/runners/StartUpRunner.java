package com.learning.job_processing_platform.runners;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.learning.job_processing_platform.service.IJobService;

@Component
public class StartUpRunner implements CommandLineRunner {

    private final IJobService jobService;

    public StartUpRunner(IJobService jobService) {
        this.jobService = jobService;
    }

    @Override
    public void run(String... args) throws Exception {
        this.jobService.findJob();
    }

}
