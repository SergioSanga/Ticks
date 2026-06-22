package com.ticks.message.websocket.service;

import org.springframework.data.redis.connection.MessageListener;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticks.message.websocket.event.RealtimeBroadcast;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.nio.charset.StandardCharsets;

@Service
@Slf4j
@RequiredArgsConstructor
public class RealtimeEventSubscriber implements MessageListener{
	
	private final ObjectMapper objectMapper;
	private final SimpMessagingTemplate messagingTemplate;

	@Override
	public void onMessage(Message message, byte[] pattern) {
		try {
			String json = new String(message.getBody(), StandardCharsets.UTF_8);
			RealtimeBroadcast broadcast = objectMapper.readValue(json, RealtimeBroadcast.class);

			if(broadcast.user() != null) {
				messagingTemplate.convertAndSendToUser(
					broadcast.user(),
					broadcast.destination(),
					broadcast.event()
				);
			} else {
				messagingTemplate.convertAndSend(
					broadcast.destination(),
					broadcast.event()
				);
			}

			log.debug("Delivered realtime event to {}", broadcast.destination());
		} catch (Exception e) {
			log.error("Failed to handle realtime event from Redis", e);
		}
	}

}
