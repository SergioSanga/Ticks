package com.ticks.message.listener;

import com.ticks.message.constants.KafkaTopics;
import com.ticks.message.service.ChannelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class WorkspaceMemberJoinedListener {

    // Minimal event structure matching workspace-service NotificationEvent
    public record WorkspaceMemberJoinedEvent(
            String eventId,
            String eventType,
            UUID recipientUserId,
            UUID actorUserId,
            UUID workspaceId,
            String notificationType,
            String title,
            String message,
            String linkType,
            UUID linkId,
            UUID conversationId,
            java.time.LocalDateTime occurredAt,
            String correlationId,
            String titleKey,
            List<String> titleArgs,
            String messageKey,
            List<String> messageArgs
    ) {}

    private final ChannelService channelService;

    public WorkspaceMemberJoinedListener(ChannelService channelService) {
        this.channelService = channelService;
    }

    @KafkaListener(
            topics = KafkaTopics.WORKSPACE_EVENTS,
            groupId = "message-service-workspace-events",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onWorkspaceMemberJoined(WorkspaceMemberJoinedEvent event) {
        if (!KafkaTopics.WORKSPACE_MEMBER_JOINED.equals(event.eventType())) {
            return;
        }

        UUID workspaceId = event.workspaceId();
        UUID userId = event.recipientUserId();

        log.info("Received workspace.member.joined event: workspaceId={}, userId={}", workspaceId, userId);

        tryJoinWithRetry(workspaceId, userId, 0);
    }

    private void tryJoinWithRetry(UUID workspaceId, UUID userId, int attempt) {
        try {
            channelService.autoJoinPublicChannels(workspaceId, userId);
            boolean hasGeneral = channelService.hasGeneralChannel(workspaceId);
            if (!hasGeneral && attempt < 3) {
                long delayMs = 500L * (attempt + 1);
                log.warn("General channel not found for user {} in workspace {}, retrying in {}ms (attempt {})",
                        userId, workspaceId, delayMs, attempt + 1);
                CompletableFuture.delayedExecutor(delayMs, TimeUnit.MILLISECONDS)
                        .execute(() -> tryJoinWithRetry(workspaceId, userId, attempt + 1));
            } else {
                log.info("Successfully auto-joined user {} to public channels in workspace {} (attempt {}, generalFound={})", userId, workspaceId, attempt + 1, hasGeneral);
            }
        } catch (Exception e) {
            if (attempt < 3) {
                long delayMs = 500L * (attempt + 1);
                log.warn("Auto-join attempt {} failed for user {} in workspace {}, retrying in {}ms: {}",
                        attempt + 1, userId, workspaceId, delayMs, e.getMessage());
                CompletableFuture.delayedExecutor(delayMs, TimeUnit.MILLISECONDS)
                        .execute(() -> tryJoinWithRetry(workspaceId, userId, attempt + 1));
            } else {
                log.error("Failed to auto-join user {} to public channels in workspace {} after {} attempts", userId, workspaceId, attempt + 1, e);
            }
        }
    }
}