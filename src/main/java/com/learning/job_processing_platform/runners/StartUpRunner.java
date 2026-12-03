package com.learning.job_processing_platform.runners;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import com.learning.job_processing_platform.service.JobServiceImpl;

@Component
public class StartUpRunner implements CommandLineRunner {
	private final ApplicationContext applicationContext;

	public StartUpRunner(ApplicationContext applicationContext) {
		this.applicationContext = applicationContext;
	}

	@Override
	public void run(String... args) throws Exception {
		var jobService1 = applicationContext.getBean(JobServiceImpl.class);
		var jobService2 = applicationContext.getBean(JobServiceImpl.class);
		System.out.println(
				String.format("Is Both service are same = %b", jobService1 == jobService2));

	}

}
