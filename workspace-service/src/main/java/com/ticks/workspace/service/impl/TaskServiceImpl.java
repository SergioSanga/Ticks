package com.ticks.workspace.service.impl;

import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.request.UpdateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskAssigneeDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.entity.TaskAssigneeEntity;
import com.ticks.workspace.entity.TaskEntity;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.enums.TaskStatus;
import com.ticks.workspace.exception.ConflictException;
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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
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

        if (taskRepository.existsByWorkspaceIdAndCode(workspaceId, dto.code())) {
            throw new ConflictException("error.task.code_exists", dto.code());
        }

        TaskEntity task = new TaskEntity(workspace, userId, dto.title(), dto.code());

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

    @Transactional(readOnly = true)
    @Override
    public List<TaskResponseDto> findAll(UUID workspaceId, UUID userId) {
        return findAll(workspaceId, userId, com.ticks.workspace.enums.TaskScope.ALL);
    }

    @Transactional(readOnly = true)
    @Override
    public List<TaskResponseDto> findAll(UUID workspaceId, UUID userId, com.ticks.workspace.enums.TaskScope scope) {
        return findAll(workspaceId, userId, scope, null);
    }

    @Transactional(readOnly = true)
    @Override
    public List<TaskResponseDto> findAll(UUID workspaceId, UUID userId, com.ticks.workspace.enums.TaskScope scope, UUID channelId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));
        validateMemberAccess(workspace, userId);
        List<TaskEntity> tasks = scope == com.ticks.workspace.enums.TaskScope.PARTICIPATING
                ? taskRepository.findParticipatingByWorkspaceId(workspaceId, userId)
                : taskRepository.findByWorkspaceId(workspaceId);
        return tasks.stream()
                .filter(task -> channelId == null || channelId.equals(task.getChannelId()))
                .map(task -> buildResponse(task, task.getCreatedBy()))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public TaskResponseDto findById(UUID workspaceId, UUID taskId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));
        validateMemberAccess(workspace, userId);
        TaskEntity task = taskRepository.findByIdAndWorkspaceId(taskId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.task.not_found"));
        return buildResponse(task, task.getCreatedBy());
    }

    @Transactional
    @Override
    public TaskResponseDto update(UpdateTaskRequestDto dto, UUID workspaceId, UUID taskId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));
        validateMemberAccess(workspace, userId);
        TaskEntity task = taskRepository.findByIdAndWorkspaceId(taskId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.task.not_found"));
        authorizeTaskEdit(task, userId);
        applyFields(task, dto, workspaceId, userId);
        TaskEntity saved = taskRepository.save(task);
        return buildResponse(saved, saved.getCreatedBy());
    }

    private void authorizeTaskEdit(TaskEntity task, UUID userId) {
        boolean isCreator = task.getCreatedBy().equals(userId);
        boolean isAssignee = task.getAssignees().stream().anyMatch(a -> a.getUserId().equals(userId));
        if (!isCreator && !isAssignee) {
            throw new ForbiddenException("error.task.edit_forbidden");
        }
    }

    private void applyFields(TaskEntity task, UpdateTaskRequestDto dto, UUID workspaceId, UUID userId) {
        if (dto.code() != null && !dto.code().equals(task.getCode())) {
            if (taskRepository.existsByWorkspaceIdAndCode(task.getWorkspace().getId(), dto.code())) {
                throw new ConflictException("error.task.code_exists", dto.code());
            }
            task.updateCode(dto.code());
        }
        if (dto.title() != null) {
            task.updateTitle(dto.title());
        }
        if (dto.description() != null) {
            task.updateDescription(dto.description());
        }
        if (dto.status() != null) {
            if (dto.status() == TaskStatus.DONE) {
                task.markCompleted();
            } else {
                task.changeStatus(dto.status());
            }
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
            syncAssignees(task, new HashSet<>(dto.assigneeIds()), workspaceId, userId);
        }
    }

    private void syncAssignees(TaskEntity task, Set<UUID> newIds, UUID workspaceId, UUID userId) {
        Set<UUID> existingIds = task.getAssignees().stream()
                .map(TaskAssigneeEntity::getUserId)
                .collect(Collectors.toSet());
        task.getAssignees().removeIf(a -> !newIds.contains(a.getUserId()));
        for (UUID assigneeId : newIds) {
            if (!existingIds.contains(assigneeId)) {
                TaskAssigneeEntity assignee = new TaskAssigneeEntity(task, assigneeId);
                task.addAssignee(assignee);
                workspaceEventPublisher.publishTaskAssigned(workspaceId, task.getId(), assigneeId, userId, task.getTitle());
            }
        }
    }

    @Transactional
    @Override
    public void delete(UUID workspaceId, UUID taskId, UUID userId) {
        WorkspaceEntity workspace = workspaceRepository.findActiveById(workspaceId)
                .orElseThrow(() -> new NotFoundException("error.workspace.not_found"));
        validateMemberAccess(workspace, userId);
        TaskEntity task = taskRepository.findByIdAndWorkspaceId(taskId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.task.not_found"));
        if (!task.getCreatedBy().equals(userId)) {
            throw new ForbiddenException("error.task.delete_forbidden");
        }
        task.delete();
        taskRepository.save(task);
    }

    @Transactional
    @Override
    public void clearMessageLink(UUID messageId) {
        List<TaskEntity> tasks = taskRepository.findByMessageId(messageId);
        for (TaskEntity task : tasks) {
            task.clearMessageLink();
            taskRepository.save(task);
        }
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
                task.getCode(),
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
