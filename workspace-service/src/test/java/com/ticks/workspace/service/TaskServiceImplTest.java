package com.ticks.workspace.service;

import com.ticks.workspace.dto.request.CreateTaskRequestDto;
import com.ticks.workspace.dto.response.TaskAssigneeDto;
import com.ticks.workspace.dto.response.TaskResponseDto;
import com.ticks.workspace.entity.TaskAssigneeEntity;
import com.ticks.workspace.entity.TaskEntity;
import com.ticks.workspace.entity.WorkspaceEntity;
import com.ticks.workspace.enums.TaskPriority;
import com.ticks.workspace.enums.TaskScope;
import com.ticks.workspace.enums.TaskStatus;
import com.ticks.workspace.exception.ForbiddenException;
import com.ticks.workspace.exception.NotFoundException;
import com.ticks.workspace.gateway.authservice.AuthServiceClient;
import com.ticks.workspace.gateway.authservice.dto.response.UserResponse;
import com.ticks.workspace.repository.TaskRepository;
import com.ticks.workspace.repository.WorkspaceMemberRepository;
import com.ticks.workspace.repository.WorkspaceRepository;
import com.ticks.workspace.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private WorkspaceEventPublisher workspaceEventPublisher;

    @Mock
    private AuthServiceClient authServiceClient;

    private TaskServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TaskServiceImpl(
                taskRepository, workspaceRepository, workspaceMemberRepository,
                workspaceEventPublisher, authServiceClient
        );
    }

    @Test
    void createSavesTaskAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();
        CreateTaskRequestDto request = new CreateTaskRequestDto(
                "SYN-128", "Implement login", "Auth feature", TaskPriority.HIGH,
                LocalDate.now(), null, null, Set.of(assigneeId)
        );
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        TaskEntity task = new TaskEntity(workspace, userId, "Implement login");
        TaskEntity saved = new TaskEntity(workspace, userId, "Implement login");
        TaskAssigneeEntity assignee = new TaskAssigneeEntity(saved, assigneeId);
        saved.addAssignee(assignee);
        UserResponse creatorUser = new UserResponse(userId, "johndoe", "john@test.com", "John Doe", null, null, null, null);
        UserResponse assigneeUser = new UserResponse(assigneeId, "janedoe", "jane@test.com", "Jane Doe", null, null, null, null);
        TaskResponseDto expected = new TaskResponseDto(
                saved.getId(), "SYN-128", workspaceId, "Implement login", "Auth feature",
                TaskStatus.TODO, TaskPriority.HIGH, LocalDate.now(), null,
                userId, "johndoe", "John Doe", null, null,
                List.of(new TaskAssigneeDto(assignee.getId(), assigneeId, "janedoe", "Jane Doe")),
                LocalDateTime.now(), LocalDateTime.now()
        );

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(taskRepository.save(any(TaskEntity.class))).thenReturn(saved);
        when(authServiceClient.getUsersBatch(any())).thenReturn(Map.of(userId, creatorUser, assigneeId, assigneeUser));

        TaskResponseDto result = service.create(request, workspaceId, userId);

        assertThat(result.workspaceId()).isEqualTo(workspaceId);
        assertThat(result.title()).isEqualTo("Implement login");
        assertThat(result.createdBy()).isEqualTo(userId);
        assertThat(result.assignees()).hasSize(1);
        verify(workspaceEventPublisher).publishTaskAssigned(workspaceId, saved.getId(), assigneeId, userId, "Implement login");
    }

    @Test
    void createThrowsWhenWorkspaceNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CreateTaskRequestDto request = new CreateTaskRequestDto("SYN-1", "Task", null, null, null, null, null, null);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request, workspaceId, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.workspace.not_found");
    }

    @Test
    void createThrowsWhenUserNotMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        CreateTaskRequestDto request = new CreateTaskRequestDto("SYN-1", "Task", null, null, null, null, null, null);
        WorkspaceEntity workspace = workspaceWithId(workspaceId, ownerId);

        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request, workspaceId, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.workspace.access_denied");
    }

    @Test
    void findAllFiltersByChannelWithinAuthorizedWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        TaskEntity matching = new TaskEntity(workspace, userId, "Channel task");
        matching.updateChannelId(channelId);
        TaskEntity otherChannel = new TaskEntity(workspace, userId, "Other channel");
        otherChannel.updateChannelId(UUID.randomUUID());
        TaskEntity unlinked = new TaskEntity(workspace, userId, "Workspace task");
        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(taskRepository.findByWorkspaceId(workspaceId)).thenReturn(List.of(matching, otherChannel, unlinked));
        when(authServiceClient.getUsersBatch(any())).thenReturn(Map.of());

        assertThat(service.findAll(workspaceId, userId, TaskScope.ALL, channelId))
                .extracting(TaskResponseDto::title).containsExactly("Channel task");
        assertThat(service.findAll(workspaceId, userId))
                .extracting(TaskResponseDto::title).containsExactly("Channel task", "Other channel", "Workspace task");
        assertThat(service.findAll(workspaceId, userId, TaskScope.ALL, UUID.randomUUID())).isEmpty();
    }

    @Test
    void channelFilterPreservesParticipatingScope() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        TaskEntity task = new TaskEntity(workspace, userId, "My task");
        task.updateChannelId(channelId);
        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(taskRepository.findParticipatingByWorkspaceId(workspaceId, userId)).thenReturn(List.of(task));
        when(authServiceClient.getUsersBatch(any())).thenReturn(Map.of());

        assertThat(service.findAll(workspaceId, userId, TaskScope.PARTICIPATING, channelId)).hasSize(1);
        verify(taskRepository, never()).findByWorkspaceId(any());
    }

    @Test
    void channelFilterDoesNotBypassWorkspaceMembership() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(workspaceRepository.findActiveById(workspaceId))
                .thenReturn(Optional.of(workspaceWithId(workspaceId, UUID.randomUUID())));
        when(workspaceMemberRepository.findByWorkspaceIdAndUserIdAndIsActiveTrue(workspaceId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findAll(workspaceId, userId, TaskScope.ALL, UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);
        verify(taskRepository, never()).findByWorkspaceId(any());
        verify(authServiceClient, never()).getUsersBatch(any());
    }

    @Test
    void channelFilterRejectsUnavailableWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findAll(workspaceId, UUID.randomUUID(), TaskScope.ALL, UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
        verify(taskRepository, never()).findByWorkspaceId(any());
    }

    @Test
    void viewingTasksDoesNotGrantEditOrDeletePermission() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        WorkspaceEntity workspace = workspaceWithId(workspaceId, userId);
        TaskEntity task = new TaskEntity(workspace, UUID.randomUUID(), "Someone else's task");
        when(workspaceRepository.findActiveById(workspaceId)).thenReturn(Optional.of(workspace));
        when(taskRepository.findByIdAndWorkspaceId(taskId, workspaceId)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> service.update(null, workspaceId, taskId, userId))
                .isInstanceOf(ForbiddenException.class).hasMessageContaining("error.task.edit_forbidden");
        assertThatThrownBy(() -> service.delete(workspaceId, taskId, userId))
                .isInstanceOf(ForbiddenException.class).hasMessageContaining("error.task.delete_forbidden");
        verify(taskRepository, never()).save(any());
    }

    private WorkspaceEntity workspaceWithId(UUID id, UUID ownerId) {
        WorkspaceEntity workspace = new WorkspaceEntity("Team", "team", null, "CODE", ownerId) {
            @Override
            public UUID getId() { return id; }
        };
        return workspace;
    }
}
