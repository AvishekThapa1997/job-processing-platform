package com.learning.job_processing_platform.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import com.learning.job_processing_platform.repository.IJobRepository;

@Component
public class JobServiceImpl implements IJobService {

	private final IJobRepository jobRepository;

	private final IJobRepository testJobRepository;

	public JobServiceImpl(IJobRepository jobRepository,
			@Qualifier("jobRepositoryTestImpl") IJobRepository testJobRepository) {
		this.jobRepository = jobRepository;
		this.testJobRepository = testJobRepository;
	}

	@Override
	public void findJob() {
		System.out.println("==========LEARING IOC AND SPRING DEPENDENCY INJECTION===================");
		System.out.println("\n");
		this.jobRepository.findJob();
		this.testJobRepository.findJob();
		System.out.println("\n");
		System.out.println("==========LEARING IOC AND SPRING DEPENDENCY INJECTION===================");
	}

}
