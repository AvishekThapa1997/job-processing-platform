package com.learning.job_processing_platform.repository;

import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class JobRepositoryTestImpl implements IJobRepository {

	public JobRepositoryTestImpl() {
		System.out.println("INITIATING TEST REPOSITORY");
	}

	@PostConstruct
	public void initialize() {
		System.out.println("AFTER TEST REPOSITORY INITIALIZATION");
	}

	@PreDestroy
	public void cleanup() {
		System.out.println("BEFORE DESTROYING TEST REPOSITORY");
	}

	@Override
	public void findJob() {
		System.out.println("Test Job repository example to learn @Primary and @Qualifier");
	}

}
