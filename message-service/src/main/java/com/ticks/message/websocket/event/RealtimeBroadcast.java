package com.ticks.message.websocket.event;

public record RealtimeBroadcast(
	String destination,
	RealtimeEvent<Object> event
) {
}
