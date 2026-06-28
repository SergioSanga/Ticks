package com.ticks.message.websocket.service;

import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserStatusService {

    private final ConcurrentHashMap<UUID, String> userStatuses = new ConcurrentHashMap<>();
    private final RealtimeEventPublisher realtimeEventPublisher;

    public UserStatusService(RealtimeEventPublisher realtimeEventPublisher) {
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public void updateStatus(UUID userId, String status) {
        userStatuses.put(userId, status);
        broadcastStatusChange(userId, status, RealtimeEventTypeEnum.USER_STATUS_CHANGED);
    }

    public void removeUser(UUID userId) {
        userStatuses.remove(userId);
        broadcastStatusChange(userId, "OFFLINE", RealtimeEventTypeEnum.USER_OFFLINE);
    }

    public String getStatus(UUID userId) {
        return userStatuses.getOrDefault(userId, "OFFLINE");
    }

    public Map<UUID, String> getStatuses(Set<UUID> userIds) {
        Map<UUID, String> result = new java.util.HashMap<>();
        for (UUID userId : userIds) {
            result.put(userId, getStatus(userId));
        }
        return Collections.unmodifiableMap(result);
    }

    private void broadcastStatusChange(UUID userId, String status, RealtimeEventTypeEnum eventType) {
        Map<String, String> payload = new java.util.HashMap<>();
        payload.put("userId", userId.toString());
        payload.put("status", status);

        RealtimeEvent<Object> event = RealtimeEvent.now(
                eventType,
                null,
                null,
                Collections.unmodifiableMap(payload)
        );

        realtimeEventPublisher.publishToChannel(ApiRoutes.TOPIC_PRESENCE, event);
    }
}
