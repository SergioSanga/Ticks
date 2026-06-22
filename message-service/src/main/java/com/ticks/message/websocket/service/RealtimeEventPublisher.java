package com.ticks.message.websocket.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.websocket.constants.RealtimeChannels;
import org.springframework.stereotype.Service;
import com.ticks.message.websocket.event.RealtimeBroadcast;
import com.ticks.message.websocket.event.RealtimeEvent;
import org.springframework.data.redis.core.StringRedisTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Service
@Slf4j
@RequiredArgsConstructor
public class RealtimeEventPublisher {
	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	public void publishToChannel(String destination, RealtimeEvent<Object> event) {
		publish(RealtimeBroadcast.toChannel(destination, event));
	}

	public void publishToUser(String user, String destination, RealtimeEvent<Object> event) {
		publish(RealtimeBroadcast.toUser(user, destination, event));
	}

	private void publish(RealtimeBroadcast broadcast) {
		try {
			String json = objectMapper.writeValueAsString(broadcast);
			redisTemplate.convertAndSend(RealtimeChannels.REALTIME_EVENTS, json);
			log.debug("Published realtime event to {}", broadcast.destination());
		} catch (JsonProcessingException e) {
			log.error("Failed to serialize realtime event for {}", broadcast.destination(), e);
		}
	}
}
