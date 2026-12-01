package com.learning.job_processing_platform.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.learning.job_processing_platform.client.IRedisClient;
import com.learning.job_processing_platform.client.RedisClientImpl;
import com.learning.job_processing_platform.client.RedisTestImpl;

@Configuration
public class AppConfig {

    @Bean
    @Primary
    public IRedisClient getRedisClient() {
        return new RedisClientImpl(6379, "localhost");
    }

    @Bean
    public IRedisClient getRedisTestClient() {
        return new RedisTestImpl();
    }
}
