package com.learning.job_processing_platform.repository;

import org.springframework.stereotype.Component;

@Component
public class JobRepositoryTestImpl implements IJobRepository {

	@Override
	public void findJob() {
		System.out.println("Test Job repository example to learn @Primary and @Qualifier");
	}

}
