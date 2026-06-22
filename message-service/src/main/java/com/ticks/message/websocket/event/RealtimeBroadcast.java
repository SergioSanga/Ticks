package com.ticks.message.websocket.event;

public record RealtimeBroadcast(
	String destination,
	String user,
	RealtimeEvent<Object> event
) {

	public static RealtimeBroadcast toChannel(String destination, RealtimeEvent<Object> event) {
		return new RealtimeBroadcast(destination, null, event);
	}

	public static RealtimeBroadcast toUser(String user, String destination, RealtimeEvent<Object> event) {
		return new RealtimeBroadcast(destination, user, event);
	}
}
