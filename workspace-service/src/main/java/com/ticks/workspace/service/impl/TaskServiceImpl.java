package com.ticks.workspace.service.impl;

import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskAssigneeDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.entity.TaskAssigneeEntity;
import com.ticks.workspace.entity.TaskEntity;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.exception.ForbiddenException;
import com.ticks.workspace.exception.NotFoundException;
import com.ticks.workspace.gateway.authservice.AuthServiceClient;
import com.ticks.workspace.gateway.authservice.dto.response.UserResponse;
import com.ticks.workspace.repository.TaskRepository;
import com.ticks.workspace.repository.WorkspaceMemberRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import com.ticks.workspace.service.TaskService;
import com.ticks.workspace.service.WorkspaceEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceEventPublisher workspaceEventPublisher;
    private final AuthServiceClient authServiceClient;

    public TaskServiceImpl(TaskRepository taskRepository,
                           WorkspaceRepository workspaceRepository,
                           WorkspaceMemberRepository workspaceMemberRepository,
                           WorkspaceEventPublisher workspaceEventPublisher,
                           AuthServiceClient authServiceClient) {
        this.taskRepository = taskRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.workspaceEventPublisher = workspaceEventPublisher;
        this.authServiceClient = authServiceClient;
    }

    @Transactional
    @Override
    public TaskResponseDto create(CreateTaskRequestDto dto, UUID workspaceId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));

        validateMemberAccess(workspace, userId);

        TaskEntity task = new TaskEntity(workspace, userId, dto.title());

        if (dto.description() != null) {
            task.updateDescription(dto.description());
        }
        if (dto.priority() != null) {
            task.changePriority(dto.priority());
        }
        if (dto.dueDate() != null) {
            task.scheduleDueDate(dto.dueDate());
        }
        if (dto.channelId() != null) {
            task.updateChannelId(dto.channelId());
        }
        if (dto.messageId() != null) {
            task.updateMessageId(dto.messageId());
        }

        if (dto.assigneeIds() != null) {
            for (UUID assigneeId : dto.assigneeIds()) {
                task.addAssignee(new TaskAssigneeEntity(task, assigneeId));
            }
        }

        TaskEntity saved = taskRepository.save(task);

        for (TaskAssigneeEntity assignee : saved.getAssignees()) {
            workspaceEventPublisher.publishTaskAssigned(
                    workspaceId, saved.getId(), assignee.getUserId(), userId, saved.getTitle());
        }

        return buildResponse(saved, userId);
    }

    private TaskResponseDto buildResponse(TaskEntity task, UUID creatorUserId) {
        List<UUID> userIds = Stream.concat(
                Stream.of(creatorUserId),
                task.getAssignees().stream().map(TaskAssigneeEntity::getUserId)
        ).distinct().toList();

        Map<UUID, UserResponse> userMap = authServiceClient.getUsersBatch(userIds);

        UserResponse creatorUser = userMap.get(creatorUserId);
        List<TaskAssigneeDto> assigneeDtos = new ArrayList<>();
        for (TaskAssigneeEntity assignee : task.getAssignees()) {
            UserResponse user = userMap.get(assignee.getUserId());
            assigneeDtos.add(new TaskAssigneeDto(
                    assignee.getId(),
                    assignee.getUserId(),
                    user != null ? user.username() : null,
                    user != null ? user.name() : null
            ));
        }

        return new TaskResponseDto(
                task.getId(),
                task.getWorkspace().getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getPriority(),
                task.getDueDate(),
                task.getCompletedAt(),
                task.getCreatedBy(),
                creatorUser != null ? creatorUser.username() : null,
                creatorUser != null ? creatorUser.name() : null,
                task.getChannelId(),
                task.getMessageId(),
                assigneeDtos,
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }

    private void validateMemberAccess(WorkspaceEntity workspace, UUID userId) {
        if (workspace.getOwnerId().equals(userId)) {
            return;
        }
        workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspace.getId(), userId)
                .orElseThrow(() -> new ForbiddenException("error.workspace.access_denied"));
    }
}
