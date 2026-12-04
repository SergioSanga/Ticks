package com.ticks.message.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.websocket")
public record WebSocketProperties(
	long heartbeatIntervalMs,
	ChannelPool inbound,
	ChannelPool outbound,
	Transport transport
) {

	public record ChannelPool(
		int corePoolSize,
		int maxPoolSize,
		int queueCapacity
	){}

	public record Transport(
		int maxMessageSize,
		int sendBufferSize,
		int sendTimeLimitMs
	){}
}

