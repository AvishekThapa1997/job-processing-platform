package com.learning.job_processing_platform.runners;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.learning.job_processing_platform.client.IRedisClient;
import com.learning.job_processing_platform.service.IJobService;

@Component
public class StartUpRunner implements CommandLineRunner {

	private final IJobService jobService;
	private final IJobService jobService2;
	private final IRedisClient redisClient;
	private final IRedisClient redisClient2;

	public StartUpRunner(IJobService jobService, IRedisClient redisClient,
			IJobService jobService2,
			@Qualifier("getRedisTestClient") IRedisClient redisClient2) {
		this.jobService = jobService;
		this.redisClient = redisClient;
		this.jobService2 = jobService2;
		this.redisClient2 = redisClient2;
	}

	@Override
	public void run(String... args) throws Exception {
		this.jobService.findJob();
		this.redisClient.connect();
		this.redisClient2.connect();

		System.out.println(String.format("Jobservice1 == Jobservice2 : %b", this.jobService == this.jobService2));
		System.out.println(String.format("RedisClient == RedisClient2 : %b", this.redisClient == this.redisClient2));
	}

}
