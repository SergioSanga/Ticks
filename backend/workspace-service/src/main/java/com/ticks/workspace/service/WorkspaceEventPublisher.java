package com.ticks.workspace.service;

import com.ticks.workspace.constants.KafkaTopics;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.event.NotificationEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class WorkspaceEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public WorkspaceEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishMemberJoined(WorkspaceResponseDto workspace, UUID userId, UUID actorUserId) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.WORKSPACE_MEMBER_JOINED,
                userId,
                actorUserId,
                workspace.id(),
                "EVENT",
                "Workspace joined",
                "You joined " + workspace.name() + ".",
                "CHANNEL",
                workspace.id(),
                null,
                LocalDateTime.now(),
                null,
                "notification.workspaceJoined.title",
                null,
                "notification.workspaceJoined.message",
                List.of(workspace.name())
        ));
    }

    public void publishMemberRemoved(UUID workspaceId, UUID targetUserId, UUID actorUserId) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.WORKSPACE_MEMBER_REMOVED,
                targetUserId,
                actorUserId,
                workspaceId,
                "EVENT",
                "Workspace access removed",
                "You were removed from a workspace.",
                "CHANNEL",
                workspaceId,
                null,
                LocalDateTime.now(),
                null,
                "notification.workspaceRemoved.title",
                null,
                "notification.workspaceRemoved.message",
                null
        ));
    }

    public void publishTaskAssigned(UUID workspaceId, UUID taskId, UUID assigneeId, UUID actorUserId, String taskTitle) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.TASK_ASSIGNED,
                assigneeId,
                actorUserId,
                workspaceId,
                "TASK",
                "Task assigned",
                taskTitle,
                "TASK",
                taskId,
                null,
                LocalDateTime.now(),
                null,
                "notification.taskAssigned.title",
                null,
                null,
                null
        ));
    }

    public void publishCalendarEventInvited(UUID workspaceId, UUID eventId, UUID attendeeId, UUID actorUserId, String eventTitle) {
        publish(new NotificationEvent(
                UUID.randomUUID().toString(),
                KafkaTopics.CALENDAR_EVENT_INVITED,
                attendeeId,
                actorUserId,
                workspaceId,
                "EVENT",
                "Calendar invite",
                eventTitle,
                "EVENT",
                eventId,
                null,
                LocalDateTime.now(),
                null,
                "notification.calendarInvite.title",
                null,
                null,
                null
        ));
    }

    private void publish(NotificationEvent event) {
        kafkaTemplate.send(KafkaTopics.WORKSPACE_EVENTS, event.recipientUserId().toString(), event);
        log.info("Published workspace notification event eventId={} eventType={} key={}",
                event.eventId(), event.eventType(), event.recipientUserId());
    }
}
