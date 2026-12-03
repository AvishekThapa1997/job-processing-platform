package com.learning.job_processing_platform.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import com.learning.job_processing_platform.repository.IJobRepository;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class JobServiceImpl implements IJobService {

	private final IJobRepository jobRepository;

	private final IJobRepository testJobRepository;

	public JobServiceImpl(IJobRepository jobRepository,
			@Qualifier("jobRepositoryTestImpl") IJobRepository testJobRepository) {
		System.out.println("INITIATING SERVICE");
		this.jobRepository = jobRepository;
		this.testJobRepository = testJobRepository;
	}

	@PostConstruct
	public void initialize() {
		System.out.println("AFTER SERVICE INITIALIZATION");
	}

	@PreDestroy
	public void cleanup() {
		System.out.println("BEFORE DESTROYING SERVICE");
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
