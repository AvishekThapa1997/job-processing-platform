package com.learning.job_processing_platform.client;

public class RedisTestImpl implements IRedisClient {

	@Override
	public void connect() {
		System.out.println("Connecting Test redis");
	}

	@Override
	public void close() {
		System.out.println("CLOSING TEST REDIS CONNECTION");
	}

}
