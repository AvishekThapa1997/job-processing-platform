package com.learning.job_processing_platform.repository;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class JobRepositoryImpl implements IJobRepository {

	@Override
	public void findJob() {
		System.out.println("Find Job");
	}

}
