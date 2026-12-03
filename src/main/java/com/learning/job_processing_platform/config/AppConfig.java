package com.learning.job_processing_platform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.learning.job_processing_platform.client.IRedisClient;
import com.learning.job_processing_platform.client.RedisClientImpl;
import com.learning.job_processing_platform.client.RedisTestImpl;

@Configuration
public class AppConfig {

	@Bean(initMethod = "connect", destroyMethod = "close")
	@Primary
	public IRedisClient redisClient() {
		return new RedisClientImpl(6379, "localhost");
	}

	@Bean(initMethod = "connect", destroyMethod = "close")
	public IRedisClient redisTestClient() {
		return new RedisTestImpl();
	}

}
