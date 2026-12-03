package com.learning.job_processing_platform.client;

public class RedisClientImpl implements IRedisClient {

	private final int port;

	private final String host;

	public RedisClientImpl(int port, String host) {
		this.port = port;
		this.host = host;
	}

	@Override
	public void connect() {
		System.out.println(String.format("Connectin to redis : %d %s", port, host));
	}

	@Override
	public void close() {
		System.out.println("Closing Redis Connection");
	}

}
