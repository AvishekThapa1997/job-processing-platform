package com.learning.job_processing_platform.repository;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
@Primary
public class JobRepositoryImpl implements IJobRepository {

	public JobRepositoryImpl() {
		System.out.println("INITIATING REPOSITORY");
	}

	@PostConstruct
	public void initialize() {
		System.out.println("AFTER REPOSITORY INITIALIZATION");
	}

	@PreDestroy
	public void cleanup() {
		System.out.println("BEFORE DESTROYING REPOSITORY");
	}

	@Override
	public void findJob() {
		System.out.println("Find Job");
	}

}
